package com.daniel.components.player;

import com.daniel.components.server.ServerState;
import com.daniel.models.Player;
import com.daniel.models.Server;
import com.daniel.services.server.ServerPlayerService;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@StyleSheet("components/player-list.css")
public class PlayerList extends Div {
	private static final String HEAD_URL = "https://mc-heads.net/avatar/%s/64";
	private static final long REFRESH_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(5);

	private final ServerPlayerService playerService;
	private final Runnable countChangeListener;
	private final TextField search = new TextField();
	private final Div rows = new Div();
	private List<Player> players = List.of();
	private Server server;
	private boolean running;
	private boolean loaded;
	private boolean failed;
	private boolean refreshing;
	private long lastRefresh;

	public PlayerList(ServerPlayerService playerService, Runnable countChangeListener) {
		this.playerService = playerService;
		this.countChangeListener = countChangeListener;

		search.setPlaceholder("Search players");
		search.setAriaLabel("Search players");
		search.setPrefixComponent(VaadinIcon.SEARCH.create());
		search.setClearButtonVisible(true);
		search.setValueChangeMode(ValueChangeMode.EAGER);
		search.addValueChangeListener(_ -> render());

		rows.addClassName("player-list-rows");
		addClassName("player-list");
		Div panel = new Div(search, rows);
		panel.addClassName("player-list-panel");
		add(new H3("Players"), panel);
		render();
	}

	public int getOnlineCount() {
		return (int) players.stream().filter(Player::online).count();
	}

	public void update(ServerState state) {
		server = state.server();
		if (running == state.ready()) {
			return;
		}
		running = state.ready();
		players = players.stream()
				.map(player -> new Player(player.name(), false, player.operator(), player.banned()))
				.toList();
		loaded = false;
		failed = false;
		render();
	}

	public void refresh() {
		if (!loaded || System.nanoTime() - lastRefresh >= REFRESH_INTERVAL_NANOS) {
			loadPlayers();
		}
	}

	private void loadPlayers() {
		if (refreshing) {
			return;
		}

		refreshing = true;
		UI ui = UI.getCurrent();
		boolean requestedRunning = running;
		playerService.getPlayers(server, requestedRunning).whenComplete((currentPlayers, error) -> ui.access(() -> {
			refreshing = false;
			lastRefresh = System.nanoTime();
			if (running == requestedRunning && isAttached()) {
				showPlayers(error == null ? currentPlayers : List.of(), error != null);
			}
		}));
	}

	private void showPlayers(List<Player> currentPlayers, boolean currentlyFailed) {
		if (loaded && failed == currentlyFailed && players.equals(currentPlayers)) {
			return;
		}
		players = currentPlayers;
		failed = currentlyFailed;
		loaded = true;
		render();
		countChangeListener.run();
	}

	private void render() {
		String filter = search.getValue().strip().toLowerCase(Locale.ROOT);
		List<Player> matches = players.stream()
				.filter(player -> player.name().toLowerCase(Locale.ROOT).contains(filter))
				.toList();

		rows.removeAll();
		matches.forEach(player -> rows.add(createRow(player)));
		if (matches.isEmpty()) {
			Span message = new Span(getEmptyText());
			message.addClassName("player-list-message");
			rows.add(message);
		}
	}

	private String getEmptyText() {
		if (!loaded) {
			return "Loading players...";
		}
		if (failed) {
			return "Could not load the players";
		}
		return players.isEmpty() ? "Nobody has joined this server yet" : "No players found";
	}

	private Div createRow(Player player) {
		String playerName = player.name();
		Image head = new Image(HEAD_URL.formatted(playerName), "");
		head.addClassName("player-list-head");
		Span name = new Span(playerName);
		name.addClassName("player-list-name");
		Span status = new Span(player.online() ? "Online" : "Offline");
		status.addClassNames("player-list-status", player.online() ? "player-list-status-online" : "player-list-status-offline");
		Div info = new Div(name, status);
		info.addClassName("player-list-info");

		Button operatorButton = player.operator()
				? createButton("Deop", playerName + " loses all operator permissions.", () -> playerService.removeOperator(server, playerName))
				: createButton("Op", playerName + " gets full control over the server and can run every command.", () -> playerService.makeOperator(server, playerName));
		operatorButton.addThemeVariants(ButtonVariant.SUCCESS);
		operatorButton.setThemeVariant(ButtonVariant.PRIMARY, !player.operator());

		Button kickButton = createButton("Kick", playerName + " gets disconnected, but can join again.", () -> playerService.kick(server, playerName));
		kickButton.addThemeVariants(ButtonVariant.WARNING, ButtonVariant.PRIMARY);
		kickButton.setEnabled(player.online());

		Button banButton = player.banned()
				? createButton("Unban", playerName + " can join the server again.", () -> playerService.unban(server, playerName))
				: createButton("Ban", playerName + " gets disconnected and can't join again until you unban them.", () -> playerService.ban(server, playerName));
		banButton.addThemeVariants(ButtonVariant.ERROR);
		banButton.setThemeVariant(ButtonVariant.PRIMARY, !player.banned());

		Div row = new Div(head, info, operatorButton, kickButton, banButton);
		row.addClassName("player-list-row");
		return row;
	}

	private Button createButton(String text, String description, Supplier<CompletableFuture<String>> action) {
		Button button = new Button(text);
		button.addThemeVariants(ButtonVariant.SMALL);
		button.setEnabled(running);
		button.addClickListener(_ -> confirmAction(button, text, description, action));
		return button;
	}

	private void confirmAction(Button button, String text, String description, Supplier<CompletableFuture<String>> action) {
		ConfirmDialog dialog = new ConfirmDialog();
		dialog.setHeader(text + " this player?");
		dialog.setText(description);
		dialog.setCancelable(true);
		dialog.setConfirmText(text);
		dialog.setConfirmButtonTheme(text.equals("Ban") ? "error primary" : "primary");
		dialog.addConfirmListener(_ -> runAction(button, text, action));
		dialog.open();
	}

	private void runAction(Button button, String text, Supplier<CompletableFuture<String>> action) {
		button.setEnabled(false);
		UI ui = UI.getCurrent();
		action.get().whenComplete((response, error) -> ui.access(() -> {
			button.setEnabled(true);
			showResult(text, response, error);
			loadPlayers();
		}));
	}

	private void showResult(String action, String response, Throwable error) {
		if (error == null) {
			Notification.show(response.isEmpty() ? action + ": done" : response);
			return;
		}
		Throwable cause = error.getCause() == null ? error : error.getCause();
		Notification.show(action + " failed: " + cause.getMessage(), 10000, Notification.Position.BOTTOM_START)
				.addThemeVariants(NotificationVariant.ERROR);
	}
}
