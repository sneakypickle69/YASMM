package com.daniel.components.overview;

import com.daniel.models.Server;
import com.daniel.models.ServerStatus;
import com.daniel.repositories.ServerRepository;
import com.daniel.services.server.ServerControlService;
import com.daniel.services.server.ServerSyncService;
import com.daniel.services.stats.ResourceStatsService;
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
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.shared.Registration;
import org.springframework.data.domain.Sort;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

@StyleSheet("components/server-list.css")
public class ServerList extends Div {
	private static final String LOOPBACK_IP = "127.0.0.1";
	private static final Pattern VIRTUAL_NETWORK = Pattern.compile("docker|br-|veth|virbr|vmnet|vboxnet|tun|tap|wg");

	private final ServerRepository serverRepository;
	private final ServerControlService controlService;
	private final ResourceStatsService statsService;
	private final ServerSyncService syncService;
	private final Button toggleAllButton = new Button();
	private final Div cards = new Div();
	private final String localIp = findLocalIp();
	private List<ServerState> states = List.of();
	private Registration statsRegistration;

	public ServerList(ServerRepository serverRepository, ServerControlService controlService,
					  ResourceStatsService statsService, ServerSyncService syncService) {
		this.serverRepository = serverRepository;
		this.controlService = controlService;
		this.statsService = statsService;
		this.syncService = syncService;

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
				.map(server -> new ServerState(server, server.getStatus(), isRunning(server), isStarting(server),
						controlService.isBusy(server), controlService.isStartQueued(server), syncService.isFolderMissing(server)))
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
		return new ServerCard(server, localIp + ":" + server.getPort(), controlService.getIcon(server),
				state.running(), state.starting(), state.busy(), state.startQueued(), state.folderMissing(), () -> toggle(state));
	}

	private void toggleAll() {
		boolean anyRunning = states.stream().anyMatch(ServerState::running);
		states.stream()
				.filter(state -> state.running() == anyRunning && state.canToggle())
				.toList()
				.forEach(this::toggle);
	}

	private void toggle(ServerState state) {
		UI ui = UI.getCurrent();
		Server server = state.server();
		if (state.startQueued()) {
			controlService.cancelQueuedStart(server);
			render();
			return;
		}

		if (state.running()) {
			Notification.show("Stopping " + server.getName() + "...");
			controlService.stop(server).whenComplete((_, error) -> ui.access(() -> showResult(server, "stop", "Stopped", error)));
		} else {
			start(ui, state);
		}
		render();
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

	private static String findLocalIp() {
		try {
			return NetworkInterface.networkInterfaces()
					.filter(ServerList::isLocalNetwork)
					.sorted(Comparator.comparingInt(NetworkInterface::getIndex))
					.flatMap(NetworkInterface::inetAddresses)
					.filter(address -> address instanceof Inet4Address && address.isSiteLocalAddress())
					.map(InetAddress::getHostAddress)
					.findFirst()
					.orElse(LOOPBACK_IP);
		} catch (SocketException e) {
			return LOOPBACK_IP;
		}
	}

	private static boolean isLocalNetwork(NetworkInterface network) {
		try {
			return network.isUp()
					&& !network.isLoopback()
					&& !network.isPointToPoint()
					&& network.getHardwareAddress() != null
					&& !VIRTUAL_NETWORK.matcher(network.getName()).lookingAt();
		} catch (SocketException e) {
			return false;
		}
	}

	private record ServerState(Server server, ServerStatus status, boolean running, boolean starting, boolean busy, boolean startQueued,
							   boolean folderMissing) {
		private boolean canToggle() {
			return status == ServerStatus.CREATED && (running || !folderMissing);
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
}
