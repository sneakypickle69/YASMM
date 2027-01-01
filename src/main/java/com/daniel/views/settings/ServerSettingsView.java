package com.daniel.views.settings;

import com.daniel.components.addons.ServerAddonDialog;
import com.daniel.components.console.ServerConsole;
import com.daniel.components.create.ServerSoftware;
import com.daniel.components.player.PlayerList;
import com.daniel.components.server.CopyAddressButton;
import com.daniel.components.server.ServerActions;
import com.daniel.components.server.ServerBadge;
import com.daniel.components.server.ServerState;
import com.daniel.components.server.ServerToggleButton;
import com.daniel.components.settings.ServerSettingsDialog;
import com.daniel.models.AddonType;
import com.daniel.models.Server;
import com.daniel.repositories.ServerRepository;
import com.daniel.services.create.ModrinthService;
import com.daniel.services.server.ServerAddonService;
import com.daniel.services.server.ServerConsoleService;
import com.daniel.services.server.ServerControlService;
import com.daniel.services.server.ServerPlayerService;
import com.daniel.services.server.ServerSyncService;
import com.daniel.services.stats.ResourceStatsService;
import com.daniel.utils.network.NetworkUtils;
import com.daniel.views.overview.OverviewView;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Supplier;

@Route("settings")
@StyleSheet("views/server-settings-view.css")
public class ServerSettingsView extends VerticalLayout implements HasUrlParameter<String>, HasDynamicTitle {
	private final ServerRepository serverRepository;
	private final ResourceStatsService statsService;
	private final ServerSyncService syncService;
	private final ServerPlayerService playerService;
	private final ServerConsoleService consoleService;
	private final ServerControlService controlService;
	private final ModrinthService modrinthService;
	private final ServerAddonService addonService;
	private final ServerActions actions;
	private final Div header = new Div();
	private PlayerList playerList;
	private ServerConsole console;
	private String serverName;
	private ServerState state;
	private Registration statsRegistration;

	public ServerSettingsView(ServerRepository serverRepository, ResourceStatsService statsService,
							  ServerSyncService syncService, ServerPlayerService playerService,
							  ServerConsoleService consoleService, ServerControlService controlService,
							  ModrinthService modrinthService, ServerAddonService addonService, ServerActions actions) {
		this.serverRepository = serverRepository;
		this.statsService = statsService;
		this.syncService = syncService;
		this.playerService = playerService;
		this.consoleService = consoleService;
		this.controlService = controlService;
		this.modrinthService = modrinthService;
		this.addonService = addonService;
		this.actions = actions;

		setSizeFull();
		header.addClassName("server-settings-header");
	}

	@Override
	public void setParameter(BeforeEvent event, String name) {
		serverName = name;
		Optional<Server> server = serverRepository.findByName(name);
		if (server.isEmpty()) {
			event.rerouteToError(NotFoundException.class, "There is no server named " + name);
			return;
		}
		playerList = new PlayerList(playerService, this::renderHeader);
		console = new ServerConsole(consoleService);
		Div content = new Div(playerList, console);
		content.addClassName("server-settings-content");
		removeAll();
		add(header, content);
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
			playerList.refresh();
		}, () -> UI.getCurrent().navigate(OverviewView.class));
	}

	private void render(ServerState currentState) {
		state = currentState;
		playerList.update(state);
		console.update(state);
		renderHeader();
	}

	private void renderHeader() {
		header.removeAll();
		header.add(createInfo(), createActions());
	}

	private Div createInfo() {
		Div details = new Div(new Span(state.getPlayerText(playerList.getOnlineCount())));
		details.addClassName("server-settings-row");
		ServerBadge.createBadges(state).forEach(details::add);
		state.getStatusText().ifPresent(text -> {
			Span status = new Span(text);
			state.getStatusDetails().ifPresent(status::setTitle);
			details.add(status);
		});

		Button backButton = new Button(VaadinIcon.ARROW_LEFT.create(), _ -> UI.getCurrent().navigate(OverviewView.class));
		backButton.addThemeVariants(ButtonVariant.LARGE, ButtonVariant.TERTIARY);
		backButton.setTooltipText("Back to the overview");
		backButton.setAriaLabel("Back to the overview");

		Div info = new Div(backButton, new Div(new H2(serverName), details));
		info.addClassName("server-settings-info");
		return info;
	}

	private Div createActions() {
		String address = NetworkUtils.getLocalIp() + ":" + state.server().getPort();
		CopyAddressButton copyButton = new CopyAddressButton(address);
		copyButton.setText("IP: " + address);
		copyButton.setIconAfterText(true);
		copyButton.addThemeVariants(ButtonVariant.LARGE);

		ServerToggleButton toggleButton = new ServerToggleButton(state, () -> {
			actions.toggle(state);
			refresh();
		});
		toggleButton.setText(state.running() ? "Stop" : state.startQueued() ? "Cancel" : "Start");
		toggleButton.addThemeVariants(ButtonVariant.LARGE);

		Div buttons = new Div(copyButton, toggleButton);
		buttons.addClassName("server-settings-row");

		Button settingsButton = new Button("Server Settings", VaadinIcon.COG.create(), _ ->
				openDialog("settings", () -> new ServerSettingsDialog(state, controlService, actions)));
		settingsButton.setIconAfterText(true);
		settingsButton.addThemeVariants(ButtonVariant.LARGE);
		settingsButton.setEnabled(state.canChangeSettings());

		Div settingsButtons = new Div();
		settingsButtons.addClassName("server-settings-row");
		getAddonType().map(this::createAddonButton).ifPresent(settingsButtons::add);
		settingsButtons.add(settingsButton);

		Div buttonRows = new Div(buttons, settingsButtons);
		buttonRows.addClassName("server-settings-buttons");
		return buttonRows;
	}

	private Optional<AddonType> getAddonType() {
		Server server = state.server();
		return Arrays.stream(ServerSoftware.values())
				.filter(software -> software.name().equals(server.getSoftware()) && server.getVersion() != null)
				.findFirst()
				.flatMap(ServerSoftware::getAddonType);
	}

	private Button createAddonButton(AddonType type) {
		Button button = new Button(type.getTitle(), VaadinIcon.PUZZLE_PIECE.create(), _ ->
				openDialog(type.getFolder(), () -> new ServerAddonDialog(state, type, modrinthService, addonService, actions)));
		button.setIconAfterText(true);
		button.addThemeVariants(ButtonVariant.LARGE, ButtonVariant.SUCCESS);
		button.setEnabled(state.canChangeSettings());
		return button;
	}

	private void openDialog(String name, Supplier<Dialog> dialog) {
		try {
			dialog.get().open();
		} catch (RuntimeException e) {
			Notification.show("Could not load the " + name + ": " + e.getMessage(), 10000, Notification.Position.BOTTOM_START)
					.addThemeVariants(NotificationVariant.ERROR);
		}
	}
}
