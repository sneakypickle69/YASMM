package com.daniel.services.server;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import com.daniel.repositories.ServerRepository;
import com.daniel.services.stats.ResourceStatsService;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.logger.AwesomeLogger;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.exception.NotModifiedException;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ServerControlService {
	private static final int STOP_TIMEOUT_SECONDS = 60;
	private static final long READY_CHECK_INTERVAL_MILLIS = 1000;
	private static final String ICON_NAME = "server-icon.png";
	private static final String DEFAULT_ICON = "/META-INF/resources/images/default-server-icon.png";

	private final ServerRepository serverRepository;
	private final ResourceStatsService statsService;
	private final DockerClient dockerClient = AwesomeDockerClient.buildDockerClient();
	private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
	private final Set<Long> busyServerIds = ConcurrentHashMap.newKeySet();
	private final Set<Long> stopRequests = ConcurrentHashMap.newKeySet();
	private final Map<Long, CompletableFuture<Boolean>> queuedStarts = new ConcurrentHashMap<>();

	public ServerControlService(ServerRepository serverRepository, ResourceStatsService statsService) {
		this.serverRepository = serverRepository;
		this.statsService = statsService;
	}

	public CompletableFuture<Boolean> start(Server server) {
		stopRequests.remove(server.getId());
		return run(server, () -> AwesomeDockerClient.runContainer(dockerClient, server.getContainerId()))
				.thenApplyAsync(_ -> waitUntilReady(server), executor);
	}

	public CompletableFuture<Void> stop(Server server) {
		stopRequests.add(server.getId());
		return run(server, () -> AwesomeDockerClient.stopContainer(dockerClient, server.getContainerId(), STOP_TIMEOUT_SECONDS));
	}

	public CompletableFuture<Boolean> startWhenCreated(Server server) {
		CompletableFuture<Boolean> result = new CompletableFuture<>();
		queuedStarts.put(server.getId(), result);
		serverRepository.findById(server.getId())
				.filter(current -> current.getStatus() != ServerStatus.CREATING)
				.ifPresent(this::finishCreation);
		return result;
	}

	public void cancelQueuedStart(Server server) {
		queuedStarts.remove(server.getId());
	}

	public boolean isStartQueued(Server server) {
		return queuedStarts.containsKey(server.getId());
	}

	public void finishCreation(Server server) {
		CompletableFuture<Boolean> result = queuedStarts.remove(server.getId());
		if (result == null || server.getStatus() != ServerStatus.CREATED) {
			return;
		}

		start(server).whenComplete((ready, error) -> {
			if (error != null) {
				result.completeExceptionally(error);
			} else {
				result.complete(ready);
			}
		});
	}

	public boolean isBusy(Server server) {
		return busyServerIds.contains(server.getId());
	}

	public Optional<Path> getIcon(Server server) {
		Path folder = Path.of(server.getDataPath());
		Path icon = folder.resolve(ICON_NAME);
		if (!Files.exists(icon) && Files.isDirectory(folder)) {
			copyDefaultIcon(icon);
		}
		return Files.isReadable(icon) ? Optional.of(icon) : Optional.empty();
	}

	@PreDestroy
	void shutdown() throws IOException {
		executor.shutdownNow();
		dockerClient.close();
	}

	private CompletableFuture<Void> run(Server server, Runnable action) {
		if (!busyServerIds.add(server.getId())) {
			return CompletableFuture.completedFuture(null);
		}

		return CompletableFuture.runAsync(() -> {
			try {
				action.run();
			} catch (NotModifiedException ignored) {
			} finally {
				busyServerIds.remove(server.getId());
				statsService.refreshRunningContainers();
			}
		}, executor);
	}

	private boolean waitUntilReady(Server server) {
		while (!stopRequests.contains(server.getId())) {
			var state = AwesomeDockerClient.inspectContainer(dockerClient, server.getContainerId()).getState();
			String health = state.getHealth() == null ? "healthy" : state.getHealth().getStatus();
			if (!Boolean.TRUE.equals(state.getRunning())) {
				if (stopRequests.contains(server.getId())) {
					return false;
				}
				throw new IllegalStateException("The server stopped while starting");
			}
			if ("healthy".equals(health)) {
				return true;
			}
			if ("unhealthy".equals(health)) {
				throw new IllegalStateException("The server is not responding");
			}

			try {
				Thread.sleep(READY_CHECK_INTERVAL_MILLIS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return false;
			}
		}
		return false;
	}

	private void copyDefaultIcon(Path target) {
		try (InputStream icon = getClass().getResourceAsStream(DEFAULT_ICON)) {
			if (icon != null) {
				Files.copy(icon, target);
			}
		} catch (IOException e) {
			AwesomeLogger.warn("Could not copy the default icon to " + target + ": " + e.getMessage());
		}
	}
}
