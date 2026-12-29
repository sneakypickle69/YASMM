package com.daniel.components.overview;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.clipboard.Clipboard;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.server.streams.DownloadHandler;

import java.nio.file.Path;
import java.util.Optional;

public class ServerCard extends Div {
	private static final String DEFAULT_ICON = "images/default-server-icon.png";

	public ServerCard(Server server, String address, Optional<Path> icon, boolean running, boolean starting, boolean busy,
					  boolean startQueued, boolean folderMissing, Runnable toggleAction) {
		addClassName("server-card");
		add(
				server.getStatus() == ServerStatus.CREATING ? createSpinner() : createIcon(server, icon),
				createInfo(server, address, starting, running && busy),
				createActions(server, running, busy, startQueued, folderMissing, toggleAction)
		);
	}

	private Div createSpinner() {
		Div spinner = new Div();
		spinner.addClassName("server-card-spinner");
		spinner.getElement().setAttribute("role", "img");
		spinner.getElement().setAttribute("aria-label", "Creating");
		return spinner;
	}

	private Image createIcon(Server server, Optional<Path> icon) {
		String alt = "Icon of " + server.getName();
		Image image = icon
				.map(path -> new Image(DownloadHandler.forFile(path.toFile()).inline(), alt))
				.orElseGet(() -> new Image(DEFAULT_ICON, alt));
		image.addClassName("server-card-icon");
		return image;
	}

	private Div createInfo(Server server, String address, boolean starting, boolean stopping) {
		Span name = new Span(server.getName());
		name.addClassName("server-card-name");
		Div title = new Div(name);
		title.addClassName("server-card-row");
		if (server.getVersion() != null) {
			title.add(createBadge(server.getVersion()));
		}
		if (stopping) {
			Span stoppingBadge = createBadge("Stopping...");
			stoppingBadge.addClassName("server-card-badge-stopping");
			title.add(stoppingBadge);
		} else if (starting) {
			Span startingBadge = createBadge("Starting...");
			startingBadge.addClassName("server-card-badge-starting");
			title.add(startingBadge);
		}
		title.add(new Span("0/" + Optional.ofNullable(server.getMaxPlayers()).orElse(20) + " Players"));

		Button copyButton = new Button(VaadinIcon.COPY_O.create(), _ -> Notification.show("Copied %s to the clipboard".formatted(address)));
		copyButton.addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL);
		describe(copyButton, "Copy IP");
		Clipboard.onClick(copyButton).writeText(address);
		Div ip = new Div(new Span("IP: " + address), copyButton);
		ip.addClassName("server-card-row");

		Div info = new Div(title, ip);
		info.addClassName("server-card-info");
		return info;
	}

	private Span createBadge(String text) {
		Span badge = new Span(text);
		badge.addClassName("server-card-badge");
		return badge;
	}

	private Component createActions(Server server, boolean running, boolean busy, boolean startQueued, boolean folderMissing, Runnable toggleAction) {
		Div actions = new Div();
		actions.addClassName("server-card-row");

		if (server.getStatus() != ServerStatus.CREATED) {
			Span status = new Span(getStatusText(server, startQueued));
			if (server.getErrorMessage() != null) {
				status.setTitle(server.getErrorMessage());
			}
			actions.add(status);
		} else if (folderMissing) {
			Span status = new Span("Folder missing");
			status.setTitle("The data folder was deleted or moved. Put it back to start the server again.");
			actions.add(status);
		}

		Button settingsButton = new Button(VaadinIcon.COG.create(), _ -> UI.getCurrent().navigate("settings/" + server.getName()));
		describe(settingsButton, "Settings");

		boolean stoppable = running || startQueued;
		Button toggleButton = new Button(stoppable ? VaadinIcon.STOP.create() : VaadinIcon.PLAY.create(), _ -> toggleAction.run());
		toggleButton.addThemeVariants(ButtonVariant.PRIMARY, stoppable ? ButtonVariant.ERROR : ButtonVariant.SUCCESS);
		toggleButton.setEnabled(!busy && server.getStatus() != ServerStatus.FAILED && (running || !folderMissing));
		describe(toggleButton, getToggleText(server, running, startQueued));

		actions.add(settingsButton, toggleButton);
		return actions;
	}

	private String getStatusText(Server server, boolean startQueued) {
		if (server.getStatus() == ServerStatus.FAILED) {
			return "Failed";
		}
		return startQueued ? "Creating, starts automatically..." : "Creating...";
	}

	private String getToggleText(Server server, boolean running, boolean startQueued) {
		if (startQueued) {
			return "Cancel automatic start";
		}
		if (server.getStatus() == ServerStatus.CREATING) {
			return "Start as soon as it's created";
		}
		return running ? "Stop" : "Start";
	}

	private void describe(Button button, String text) {
		button.setTooltipText(text);
		button.setAriaLabel(text);
	}
}
