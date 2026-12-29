package com.daniel.views.settings;

import com.daniel.components.server.CopyAddressButton;
import com.daniel.components.server.ServerActions;
import com.daniel.components.server.ServerBadge;
import com.daniel.components.server.ServerState;
import com.daniel.components.server.ServerToggleButton;
import com.daniel.models.Server;
import com.daniel.repositories.ServerRepository;
import com.daniel.services.server.ServerSyncService;
import com.daniel.services.stats.ResourceStatsService;
import com.daniel.utils.network.NetworkUtils;
import com.daniel.views.overview.OverviewView;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;

import java.util.Optional;

@Route("settings")
@StyleSheet("views/server-settings-view.css")
public class ServerSettingsView extends VerticalLayout implements HasUrlParameter<String>, HasDynamicTitle {
	private final ServerRepository serverRepository;
	private final ResourceStatsService statsService;
	private final ServerSyncService syncService;
	private final ServerActions actions;
	private final Div header = new Div();
	private String serverName;
	private ServerState state;
	private Registration statsRegistration;

	public ServerSettingsView(ServerRepository serverRepository, ResourceStatsService statsService,
							  ServerSyncService syncService, ServerActions actions) {
		this.serverRepository = serverRepository;
		this.statsService = statsService;
		this.syncService = syncService;
		this.actions = actions;

		header.addClassName("server-settings-header");
		add(header);
	}

	@Override
	public void setParameter(BeforeEvent event, String name) {
		serverName = name;
		Optional<Server> server = serverRepository.findByName(name);
		if (server.isEmpty()) {
			event.rerouteToError(NotFoundException.class, "There is no server named " + name);
			return;
		}
		render(actions.getState(server.get()));
	}

	@Override
	public String getPageTitle() {
		return serverName;
	}

	@Override
	protected void onAttach(AttachEvent event) {
		UI ui = event.getUI();
		statsRegistration = statsService.addListener(() -> {
			try {
				ui.access(this::refresh);
			} catch (UIDetachedException ignored) {}
		});
		syncService.requestSync();
	}

	@Override
	protected void onDetach(DetachEvent event) {
		statsRegistration.remove();
	}

	private void refresh() {
		serverRepository.findByName(serverName).map(actions::getState).ifPresentOrElse(currentState -> {
			if (!currentState.equals(state)) {
				render(currentState);
			}
		}, () -> UI.getCurrent().navigate(OverviewView.class));
	}

	private void render(ServerState currentState) {
		state = currentState;
		header.removeAll();
		header.add(createInfo(), createActions());
	}

	private Div createInfo() {
		Div details = new Div(new Span(state.getPlayerText()));
		details.addClassName("server-settings-row");
		ServerBadge.createBadges(state).forEach(details::add);
		state.getStatusText().ifPresent(text -> {
			Span status = new Span(text);
			state.getStatusDetails().ifPresent(status::setTitle);
			details.add(status);
		});
		return new Div(new H2(serverName), details);
	}

	private Div createActions() {
		CopyAddressButton copyButton = new CopyAddressButton(NetworkUtils.getLocalIp() + ":" + state.server().getPort());
		copyButton.setText("Copy IP");
		copyButton.addThemeVariants(ButtonVariant.LARGE);

		ServerToggleButton toggleButton = new ServerToggleButton(state, () -> {
			actions.toggle(state);
			refresh();
		});
		toggleButton.setText(state.running() ? "Stop" : state.startQueued() ? "Cancel" : "Start");
		toggleButton.addThemeVariants(ButtonVariant.LARGE);

		Div buttons = new Div(copyButton, toggleButton);
		buttons.addClassName("server-settings-row");
		return buttons;
	}
}
