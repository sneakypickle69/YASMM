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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class ServerControlService {
	private static final int STOP_TIMEOUT_SECONDS = 60;
	private static final long READY_CHECK_INTERVAL_MILLIS = 1000;
	private static final int MINECRAFT_PORT = 25565;
	private static final String OLD_CONTAINER_SUFFIX = "-yasmm-old";
	private static final String ICON_NAME = "server-icon.png";
	private static final String DEFAULT_ICON = "/META-INF/resources/images/default-server-icon.png";

	private final ServerRepository serverRepository;
	private final ResourceStatsService statsService;
	private final DockerClient dockerClient = AwesomeDockerClient.buildDockerClient();
	private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
	private final Set<Long> busyServerIds = ConcurrentHashMap.newKeySet();
	private final Set<Long> updatingServerIds = ConcurrentHashMap.newKeySet();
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

	public CompletableFuture<Boolean> update(Server server, int port, String image, List<String> environmentVariables) {
		return runUpdate(server, () -> recreateContainer(server, port, image, environmentVariables));
	}

	public CompletableFuture<Boolean> updateFiles(Server server, Supplier<Runnable> download) {
		return runUpdate(server, () -> replaceFiles(server, download.get()));
	}

	private CompletableFuture<Boolean> runUpdate(Server server, Supplier<Boolean> update) {
		if (!busyServerIds.add(server.getId())) {
			return CompletableFuture.failedFuture(new IllegalStateException("The server is busy, try again in a moment"));
		}

		updatingServerIds.add(server.getId());
		return CompletableFuture.supplyAsync(() -> {
			try {
				return update.get();
			} finally {
				updatingServerIds.remove(server.getId());
				busyServerIds.remove(server.getId());
				statsService.refreshRunningContainers();
			}
		}, executor).thenCompose(wasRunning -> wasRunning ? startUpdated(server.getId()) : CompletableFuture.completedFuture(true));
	}

	public boolean isUpdating(Server server) {
		return updatingServerIds.contains(server.getId());
	}

	public Map<String, String> getSettings(Server server) {
		String[] variables = AwesomeDockerClient.inspectContainer(dockerClient, server.getContainerId()).getConfig().getEnv();
		return Arrays.stream(variables)
				.map(variable -> variable.split("=", 2))
				.filter(parts -> parts.length == 2)
				.collect(Collectors.toMap(parts -> parts[0], parts -> parts[1], (_, last) -> last));
	}

	public void saveIcon(Server server, byte[] icon) throws IOException {
		Files.write(Path.of(server.getDataPath(), ICON_NAME), icon);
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

	private boolean replaceFiles(Server server, Runnable change) {
		String containerId = server.getContainerId();
		boolean running = Boolean.TRUE.equals(AwesomeDockerClient.inspectContainer(dockerClient, containerId).getState().getRunning());
		if (running) {
			stopRequests.add(server.getId());
			AwesomeDockerClient.stopContainer(dockerClient, containerId, STOP_TIMEOUT_SECONDS);
		}

		try {
			change.run();
		} catch (RuntimeException e) {
			if (running) {
				AwesomeDockerClient.runContainer(dockerClient, containerId);
			}
			throw e;
		}
		return running;
	}

	private boolean recreateContainer(Server server, int port, String image, List<String> environmentVariables) {
		String oldId = server.getContainerId();
		if (!image.equals(server.getImage())) {
			try {
				AwesomeDockerClient.pullImage(dockerClient, image);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException("The download of the new version was interrupted");
			}
		}

		boolean running = Boolean.TRUE.equals(AwesomeDockerClient.inspectContainer(dockerClient, oldId).getState().getRunning());
		if (running) {
			stopRequests.add(server.getId());
			AwesomeDockerClient.stopContainer(dockerClient, oldId, STOP_TIMEOUT_SECONDS);
		}

		String newId = null;
		try {
			AwesomeDockerClient.renameContainer(dockerClient, oldId, server.getName() + OLD_CONTAINER_SUFFIX);
			newId = AwesomeDockerClient.createContainer(dockerClient, image, server.getName(), MINECRAFT_PORT, port,
					server.getDataPath(), environmentVariables);
			Server current = serverRepository.findById(server.getId()).orElseThrow();
			current.update(port, image, environmentVariables, newId);
			serverRepository.save(current);
		} catch (RuntimeException e) {
			restoreContainer(server, newId, running);
			throw e;
		}

		try {
			AwesomeDockerClient.removeContainer(dockerClient, oldId);
		} catch (RuntimeException e) {
			AwesomeLogger.warn("Could not remove the old container of " + server.getName() + ": " + e.getMessage());
		}
		return running;
	}

	private void restoreContainer(Server server, String newId, boolean start) {
		try {
			if (newId != null) {
				AwesomeDockerClient.removeContainer(dockerClient, newId);
			}
			String oldName = AwesomeDockerClient.inspectContainer(dockerClient, server.getContainerId()).getName();
			if (oldName.endsWith(OLD_CONTAINER_SUFFIX)) {
				AwesomeDockerClient.renameContainer(dockerClient, server.getContainerId(), server.getName());
			}
			if (start) {
				AwesomeDockerClient.runContainer(dockerClient, server.getContainerId());
			}
		} catch (RuntimeException e) {
			AwesomeLogger.warn("Could not restore the old container of " + server.getName() + ": " + e.getMessage());
		}
	}

	private CompletableFuture<Boolean> startUpdated(Long serverId) {
		return start(serverRepository.findById(serverId).orElseThrow()).exceptionally(error -> {
			Throwable cause = error.getCause() == null ? error : error.getCause();
			throw new IllegalStateException("The changes were saved, but the server did not start: " + cause.getMessage());
		});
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
