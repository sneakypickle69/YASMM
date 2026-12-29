package com.daniel.components.overview;

import com.daniel.components.server.ServerActions;
import com.daniel.components.server.ServerState;
import com.daniel.models.Server;
import com.daniel.repositories.ServerRepository;
import com.daniel.services.server.ServerControlService;
import com.daniel.services.server.ServerSyncService;
import com.daniel.services.stats.ResourceStatsService;
import com.daniel.utils.network.NetworkUtils;
import com.daniel.views.create.ServerCreationView;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.shared.Registration;
import org.springframework.data.domain.Sort;

import java.util.List;

@StyleSheet("components/server-list.css")
public class ServerList extends Div {
	private final ServerRepository serverRepository;
	private final ServerControlService controlService;
	private final ResourceStatsService statsService;
	private final ServerSyncService syncService;
	private final ServerActions actions;
	private final Button toggleAllButton = new Button();
	private final Div cards = new Div();
	private final String localIp = NetworkUtils.getLocalIp();
	private List<ServerState> states = List.of();
	private Registration statsRegistration;

	public ServerList(ServerRepository serverRepository, ServerControlService controlService,
					  ResourceStatsService statsService, ServerSyncService syncService, ServerActions actions) {
		this.serverRepository = serverRepository;
		this.controlService = controlService;
		this.statsService = statsService;
		this.syncService = syncService;
		this.actions = actions;

		Button createButton = new Button("Create", VaadinIcon.PLUS.create(), _ -> UI.getCurrent().navigate(ServerCreationView.class));
		createButton.setIconAfterText(true);
		createButton.addThemeVariants(ButtonVariant.PRIMARY);
		toggleAllButton.addClickListener(_ -> toggleAll());

		Div toolbar = new Div(createButton, toggleAllButton);
		toolbar.addClassName("server-list-toolbar");
		cards.addClassName("server-list-cards");
		addClassName("server-list");
		add(toolbar, cards);
	}

	@Override
	protected void onAttach(AttachEvent event) {
		UI ui = event.getUI();
		statsRegistration = statsService.addListener(() -> {
			try {
				ui.access(this::render);
			} catch (UIDetachedException ignored) {}
		});
		syncService.requestSync();
		render();
	}

	@Override
	protected void onDetach(DetachEvent event) {
		statsRegistration.remove();
	}

	private void render() {
		List<ServerState> currentStates = serverRepository.findAll(Sort.by("id")).stream()
				.map(actions::getState)
				.toList();
		updateCards(currentStates);
		states = currentStates;

		boolean anyRunning = states.stream().anyMatch(ServerState::running);
		toggleAllButton.setVisible(states.size() >= 2);
		toggleAllButton.setText(anyRunning ? "Stop all" : "Start all");
		toggleAllButton.setThemeVariant(ButtonVariant.ERROR, anyRunning);
		toggleAllButton.setThemeVariant(ButtonVariant.SUCCESS, !anyRunning);
		toggleAllButton.setEnabled(states.stream().noneMatch(ServerState::busy)
				&& states.stream().anyMatch(state -> state.running() == anyRunning && state.canToggle()));
	}

	private void updateCards(List<ServerState> currentStates) {
		if (!getServerIds(currentStates).equals(getServerIds(states))) {
			cards.removeAll();
			currentStates.forEach(state -> cards.add(createCard(state)));
			return;
		}

		for (int i = 0; i < currentStates.size(); i++) {
			if (!currentStates.get(i).equals(states.get(i))) {
				cards.replace(cards.getComponentAt(i), createCard(currentStates.get(i)));
			}
		}
	}

	private List<Long> getServerIds(List<ServerState> serverStates) {
		return serverStates.stream().map(state -> state.server().getId()).toList();
	}

	private ServerCard createCard(ServerState state) {
		Server server = state.server();
		return new ServerCard(state, localIp + ":" + server.getPort(), controlService.getIcon(server), () -> toggle(state));
	}

	private void toggleAll() {
		boolean anyRunning = states.stream().anyMatch(ServerState::running);
		states.stream()
				.filter(state -> state.running() == anyRunning && state.canToggle())
				.toList()
				.forEach(this::toggle);
	}

	private void toggle(ServerState state) {
		actions.toggle(state);
		render();
	}
}
