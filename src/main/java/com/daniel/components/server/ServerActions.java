package com.daniel.components.server;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import com.daniel.services.server.ServerControlService;
import com.daniel.services.server.ServerSyncService;
import com.daniel.services.stats.ResourceStatsService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

@Component
public class ServerActions {
	private final ServerControlService controlService;
	private final ResourceStatsService statsService;
	private final ServerSyncService syncService;

	public ServerActions(ServerControlService controlService, ResourceStatsService statsService, ServerSyncService syncService) {
		this.controlService = controlService;
		this.statsService = statsService;
		this.syncService = syncService;
	}

	public ServerState getState(Server server) {
		return new ServerState(server, server.getStatus(), isRunning(server), isStarting(server),
				controlService.isBusy(server), controlService.isStartQueued(server), syncService.isFolderMissing(server),
				controlService.isUpdating(server));
	}

	public void toggle(ServerState state) {
		UI ui = UI.getCurrent();
		Server server = state.server();
		if (state.startQueued()) {
			controlService.cancelQueuedStart(server);
		} else if (state.running()) {
			Notification.show("Stopping " + server.getName() + "...");
			controlService.stop(server).whenComplete((_, error) -> ui.access(() -> showResult(server, "stop", "Stopped", error)));
		} else {
			start(ui, state);
		}
	}

	public void update(Server server, int port, String image, List<String> environmentVariables) {
		update(server, () -> controlService.update(server, port, image, environmentVariables));
	}

	public void update(Server server, Supplier<CompletableFuture<Boolean>> update) {
		UI ui = UI.getCurrent();
		Notification.show("Updating " + server.getName() + "...");
		update.get()
				.whenComplete((_, error) -> ui.access(() -> showResult(server, "update", "Updated", error)));
	}

	private void start(UI ui, ServerState state) {
		Server server = state.server();
		boolean creating = state.status() == ServerStatus.CREATING;
		Notification.show(creating
				? server.getName() + " will start as soon as it's created"
				: "Starting " + server.getName() + "...");

		CompletableFuture<Boolean> result = creating ? controlService.startWhenCreated(server) : controlService.start(server);
		result.whenComplete((ready, error) -> {
			if (error != null || ready) {
				ui.access(() -> showResult(server, "start", "Started", error));
			}
		});
	}

	private void showResult(Server server, String action, String success, Throwable error) {
		if (error == null) {
			Notification.show(success + " " + server.getName()).addThemeVariants(NotificationVariant.SUCCESS);
			return;
		}

		Throwable cause = error.getCause() == null ? error : error.getCause();
		Notification.show("Could not " + action + " " + server.getName() + ": " + cause.getMessage(),
				10000, Notification.Position.BOTTOM_START).addThemeVariants(NotificationVariant.ERROR);
	}

	private boolean isRunning(Server server) {
		return server.getContainerId() != null && statsService.isRunning(server.getContainerId());
	}

	private boolean isStarting(Server server) {
		return isRunning(server)
				? statsService.isStarting(server.getContainerId())
				: controlService.isBusy(server);
	}
}
