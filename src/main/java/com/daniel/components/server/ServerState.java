package com.daniel.components.server;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;

import java.util.Optional;

public record ServerState(Server server, ServerStatus status, boolean running, boolean starting, boolean busy, boolean startQueued,
						  boolean folderMissing) {
	private static final int DEFAULT_MAX_PLAYERS = 20;

	public boolean canToggle() {
		return status == ServerStatus.CREATED && (running || !folderMissing);
	}

	public boolean stopping() {
		return running && busy;
	}

	public String getPlayerText() {
		return "0/" + Optional.ofNullable(server.getMaxPlayers()).orElse(DEFAULT_MAX_PLAYERS) + " Players";
	}

	public Optional<String> getStatusText() {
		return switch (status) {
			case FAILED -> Optional.of("Failed");
			case CREATING -> Optional.of(startQueued ? "Creating, starts automatically..." : "Creating...");
			case CREATED -> folderMissing ? Optional.of("Folder missing") : Optional.empty();
		};
	}

	public Optional<String> getStatusDetails() {
		if (status == ServerStatus.CREATED && folderMissing) {
			return Optional.of("The data folder was deleted or moved. Put it back to start the server again.");
		}
		return Optional.ofNullable(server.getErrorMessage());
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof ServerState(Server otherServer, ServerStatus otherStatus, boolean otherRunning, boolean otherStarting,
				boolean otherBusy, boolean otherStartQueued, boolean otherFolderMissing)
				&& server.getId().equals(otherServer.getId())
				&& status == otherStatus
				&& running == otherRunning
				&& starting == otherStarting
				&& busy == otherBusy
				&& startQueued == otherStartQueued
				&& folderMissing == otherFolderMissing;
	}

	@Override
	public int hashCode() {
		return server.getId().hashCode();
	}
}
