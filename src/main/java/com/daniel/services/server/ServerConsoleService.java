package com.daniel.services.server;

import com.daniel.models.Server;
import com.daniel.utils.docker.AwesomeDockerClient;
import com.daniel.utils.logger.AwesomeLogger;
import com.github.dockerjava.api.DockerClient;
import com.vaadin.flow.shared.Registration;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.io.Closeable;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Pattern;

@Service
public class ServerConsoleService {
	private static final int HISTORY_LINES = 10000;
	private static final Pattern FORMATTING = Pattern.compile("§.|\\x1B\\[[0-9;?]*[A-Za-z]");
	private static final Pattern CONNECTION_NOISE = Pattern.compile("^(\\[[^]]*] ?)+: (Rcon connection from: |Thread RCON Client ).*");
	private static final Pattern MINECRAFT_MESSAGE = Pattern.compile("^\\[[^]]*\\d{2}:\\d{2}:\\d{2}[^]]*] \\[[^]]*/(INFO|WARN)]( \\[[^]]*])*: "
			+ "|^\\[\\d{2}:\\d{2}:\\d{2} (INFO|WARN)]: ");

	private final DockerClient dockerClient = AwesomeDockerClient.buildDockerClient();
	private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
	private final Map<String, Object> commandLocks = new ConcurrentHashMap<>();

	public Registration followLog(Server server, Consumer<String> listener, Runnable endListener) {
		Closeable log = AwesomeDockerClient.followLogsSinceStart(dockerClient, server.getContainerId(), HISTORY_LINES,
				line -> acceptLine(line, listener), endListener);
		return () -> {
			try {
				log.close();
			} catch (IOException e) {
				AwesomeLogger.warn("Could not close the log of " + server.getName() + ": " + e.getMessage());
			}
		};
	}

	public void exportLog(Server server, Consumer<String> listener) throws IOException, InterruptedException {
		AwesomeDockerClient.readLogs(dockerClient, server.getContainerId(), line -> acceptLine(line, listener));
	}

	public boolean isMinecraftMessage(String line) {
		return MINECRAFT_MESSAGE.matcher(line).find();
	}

	public CompletableFuture<String> sendCommand(Server server, String command) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				synchronized (commandLocks.computeIfAbsent(server.getContainerId(), _ -> new Object())) {
					return removeFormatting(AwesomeDockerClient.runCommand(dockerClient, server.getContainerId(), "rcon-cli", "--", command));
				}
			} catch (IOException e) {
				throw new CompletionException(e);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new CompletionException(e);
			}
		}, executor);
	}

	@PreDestroy
	void shutdown() throws IOException {
		executor.shutdownNow();
		dockerClient.close();
	}

	private void acceptLine(String line, Consumer<String> listener) {
		String text = removeFormatting(line);
		if (!text.isEmpty() && !CONNECTION_NOISE.matcher(text).matches()) {
			listener.accept(text);
		}
	}

	private String removeFormatting(String text) {
		return FORMATTING.matcher(text).replaceAll("").stripTrailing();
	}
}
