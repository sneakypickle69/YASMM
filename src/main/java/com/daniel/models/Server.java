package com.daniel.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Entity
public class Server {
	private static final int MAX_ERROR_LENGTH = 2000;
	private static final int DEFAULT_MAX_PLAYERS = 20;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private String name;

	@Column(nullable = false)
	private int port;

	@Column(nullable = false, length = 4096)
	private String dataPath;

	@Column(nullable = false)
	private String image;

	private String software;

	private String version;

	private String memory;

	private Integer maxPlayers;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ServerStatus status;

	private String containerId;

	@Column(length = MAX_ERROR_LENGTH)
	private String errorMessage;

	protected Server() {
	}

	public Server(String name) {
		this.name = name;
	}

	public void startCreating(int port, String dataPath, String image, List<String> environmentVariables) {
		this.dataPath = dataPath;
		changeSettings(port, image, environmentVariables);
		status = ServerStatus.CREATING;
		containerId = null;
		errorMessage = null;
	}

	public void update(int port, String image, List<String> environmentVariables, String containerId) {
		changeSettings(port, image, environmentVariables);
		markCreated(containerId);
	}

	private void changeSettings(int port, String image, List<String> environmentVariables) {
		this.port = port;
		this.image = image;
		readSettings(environmentVariables);
	}

	private void readSettings(List<String> environmentVariables) {
		Map<String, String> settings = environmentVariables.stream()
				.map(variable -> variable.split("=", 2))
				.collect(Collectors.toMap(parts -> parts[0], parts -> parts[1]));

		software = settings.get("TYPE");
		version = settings.get("VERSION");
		memory = settings.get("MEMORY");
		maxPlayers = Integer.valueOf(settings.getOrDefault("MAX_PLAYERS", String.valueOf(DEFAULT_MAX_PLAYERS)));
	}

	public void markCreated(String containerId) {
		this.containerId = containerId;
		status = ServerStatus.CREATED;
		errorMessage = null;
	}

	public void markFailed(String message) {
		String text = String.valueOf(message);
		errorMessage = text.substring(0, Math.min(text.length(), MAX_ERROR_LENGTH));
		status = ServerStatus.FAILED;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public int getPort() {
		return port;
	}

	public String getDataPath() {
		return dataPath;
	}

	public String getImage() {
		return image;
	}

	public String getSoftware() {
		return software;
	}

	public String getVersion() {
		return version;
	}

	public String getMemory() {
		return memory;
	}

	public Integer getMaxPlayers() {
		return maxPlayers;
	}

	public ServerStatus getStatus() {
		return status;
	}

	public String getContainerId() {
		return containerId;
	}

	public String getErrorMessage() {
		return errorMessage;
	}
}
