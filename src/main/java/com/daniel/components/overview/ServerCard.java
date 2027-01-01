package com.daniel.components.overview;

import com.daniel.components.server.CopyAddressButton;
import com.daniel.components.server.ServerBadge;
import com.daniel.components.server.ServerState;
import com.daniel.components.server.ServerToggleButton;
import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import com.daniel.views.settings.ServerSettingsView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.streams.DownloadHandler;

import java.nio.file.Path;
import java.util.Optional;

public class ServerCard extends Div {
	private static final String DEFAULT_ICON = "images/default-server-icon.png";

	public ServerCard(ServerState state, String address, Optional<Path> icon, Runnable toggleAction) {
		addClassName("server-card");
		add(
				state.status() == ServerStatus.CREATING ? createSpinner() : createIcon(state.server(), icon),
				createInfo(state, address),
				createActions(state, toggleAction)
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

	private Div createInfo(ServerState state, String address) {
		RouterLink name = new RouterLink(state.server().getName(), ServerSettingsView.class, state.server().getName());
		name.addClassName("server-card-name");
		Div title = new Div(name);
		title.addClassName("server-card-row");
		ServerBadge.createBadges(state).forEach(title::add);
		title.add(new Span(state.getPlayerText(0)));

		CopyAddressButton copyButton = new CopyAddressButton(address);
		copyButton.addThemeVariants(ButtonVariant.TERTIARY, ButtonVariant.SMALL);
		Div ip = new Div(new Span("IP: " + address), copyButton);
		ip.addClassName("server-card-row");

		Div info = new Div(title, ip);
		info.addClassName("server-card-info");
		return info;
	}

	private Div createActions(ServerState state, Runnable toggleAction) {
		Div actions = new Div();
		actions.addClassName("server-card-row");
		state.getStatusText().ifPresent(text -> {
			Span status = new Span(text);
			state.getStatusDetails().ifPresent(status::setTitle);
			actions.add(status);
		});

		Button settingsButton = new Button(VaadinIcon.COG.create(),
				_ -> UI.getCurrent().navigate(ServerSettingsView.class, state.server().getName()));
		settingsButton.setTooltipText("Settings");
		settingsButton.setAriaLabel("Settings");

		actions.add(settingsButton, new ServerToggleButton(state, toggleAction));
		return actions;
	}
}
