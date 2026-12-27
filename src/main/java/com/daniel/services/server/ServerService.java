package com.daniel.services.server;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import com.daniel.repositories.ServerRepository;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.logger.AwesomeLogger;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.exception.NotFoundException;
import jakarta.annotation.PostConstruct;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ServerService {
	private final ServerRepository serverRepository;

	public ServerService(ServerRepository serverRepository) {
		this.serverRepository = serverRepository;
	}

	public Optional<Server> startCreating(String name, int port, String dataPath, String image, List<String> environmentVariables) {
		Server server = serverRepository.findByName(name).orElseGet(() -> new Server(name));
		if (server.getId() != null && server.getStatus() != ServerStatus.FAILED) {
			return Optional.empty();
		}

		server.startCreating(port, dataPath, image, environmentVariables);
		try {
			return Optional.of(serverRepository.save(server));
		} catch (DataIntegrityViolationException e) {
			return Optional.empty();
		}
	}

	public void markCreated(Long serverId, String containerId) {
		Server server = serverRepository.findById(serverId).orElseThrow();
		server.markCreated(containerId);
		serverRepository.save(server);
	}

	public void markFailed(Long serverId, String message) {
		Server server = serverRepository.findById(serverId).orElseThrow();
		server.markFailed(message);
		serverRepository.save(server);
	}

	@PostConstruct
	void recoverInterruptedServers() {
		List<Server> interrupted = serverRepository.findByStatus(ServerStatus.CREATING);
		if (interrupted.isEmpty()) {
			return;
		}

		try (DockerClient dockerClient = AwesomeDockerClient.buildDockerClient()) {
			interrupted.forEach(server -> recoverServer(dockerClient, server));
		} catch (Exception e) {
			AwesomeLogger.warn("Could not check interrupted servers: " + e.getMessage());
		}
	}

	private void recoverServer(DockerClient dockerClient, Server server) {
		try {
			markCreated(server.getId(), dockerClient.inspectContainerCmd(server.getName()).exec().getId());
		} catch (NotFoundException e) {
			markFailed(server.getId(), "YASMM was stopped while the server was being created");
		}
	}
}
