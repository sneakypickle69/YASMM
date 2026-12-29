package com.daniel.services.server;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import com.daniel.repositories.ServerRepository;
import com.daniel.services.stats.ResourceStatsService;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.logger.AwesomeLogger;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.model.Container;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class ServerSyncService {
	private static final long SYNC_INTERVAL_SECONDS = 60;

	private final ServerRepository serverRepository;
	private final ResourceStatsService statsService;
	private final DockerClient dockerClient = AwesomeDockerClient.buildDockerClient();
	private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().factory());
	private volatile Set<String> missingFolders = Set.of();

	public ServerSyncService(ServerRepository serverRepository, ResourceStatsService statsService) {
		this.serverRepository = serverRepository;
		this.statsService = statsService;
		executor.scheduleWithFixedDelay(this::sync, 0, SYNC_INTERVAL_SECONDS, TimeUnit.SECONDS);
	}

	public void requestSync() {
		executor.execute(this::sync);
	}

	public synchronized void sync() {
		try {
			List<Server> servers = serverRepository.findAll().stream()
					.filter(server -> server.getStatus() == ServerStatus.CREATED)
					.toList();
			Set<String> containerIds = AwesomeDockerClient.listContainers(dockerClient, true).stream()
					.map(Container::getId)
					.collect(Collectors.toSet());

			Set<String> currentMissingFolders = new HashSet<>();
			for (Server server : servers) {
				if (!containerIds.contains(server.getContainerId())) {
					removeServer(server);
				} else if (!Files.isDirectory(Path.of(server.getDataPath()))) {
					currentMissingFolders.add(server.getContainerId());
				}
			}
			missingFolders = currentMissingFolders;
			statsService.refreshRunningContainers();
		} catch (RuntimeException e) {
			AwesomeLogger.warn("Could not sync the servers: " + e.getMessage());
		}
	}

	public boolean isFolderMissing(Server server) {
		return server.getStatus() == ServerStatus.CREATED && missingFolders.contains(server.getContainerId());
	}

	@PreDestroy
	void shutdown() throws IOException {
		executor.shutdownNow();
		dockerClient.close();
	}

	private void removeServer(Server server) {
		serverRepository.findById(server.getId())
				.filter(current -> current.getStatus() == ServerStatus.CREATED)
				.filter(current -> server.getContainerId().equals(current.getContainerId()))
				.ifPresent(current -> {
					serverRepository.delete(current);
					AwesomeLogger.info("Removed " + current.getName() + ", its container no longer exists");
				});
	}
}
