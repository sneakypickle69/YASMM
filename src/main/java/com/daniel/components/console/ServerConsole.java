package com.daniel.components.console;

import com.daniel.components.server.ServerState;
import com.daniel.models.Server;
import com.daniel.services.server.ServerConsoleService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AttachmentType;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.tabs.TabSheetVariant;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.server.streams.DownloadEvent;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.shared.Registration;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

@StyleSheet("components/server-console.css")
public class ServerConsole extends Div {
	private static final int MAX_LINES = 500;
	private static final String HELP_TEXT = "The console shows what happens in Minecraft: chat messages, players joining and leaving, and commands. "
			+ "Type a command below to run it with full permissions, for example \"op Steve\". You don't need a / in front. "
			+ "The Logs tab shows the complete server log with errors and technical messages.";
	private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

	private final ServerConsoleService consoleService;
	private final Div consoleLines = new Div();
	private final Div logLines = new Div();
	private final TextField input = new TextField();
	private final Button sendButton = new Button("Send", _ -> sendCommand());
	private final Button exportButton = new Button("Export log", VaadinIcon.DOWNLOAD_ALT.create());
	private final List<String> history = new ArrayList<>();
	private int historyPosition;
	private String draft = "";
	private Server server;
	private boolean running;
	private Registration logRegistration;
	private AtomicBoolean logEnded = new AtomicBoolean();

	public ServerConsole(ServerConsoleService consoleService) {
		this.consoleService = consoleService;

		Icon help = VaadinIcon.QUESTION_CIRCLE_O.create();
		help.addClassName("server-console-help");
		help.setTooltipText(HELP_TEXT);
		help.getElement().setAttribute("tabindex", "0");
		help.getElement().setAttribute("role", "img");
		help.getElement().setAttribute("aria-label", HELP_TEXT);
		Div title = new Div(new H3("Console"), help);
		title.addClassName("server-console-title");

		input.setAriaLabel("Command");
		input.setValueChangeMode(ValueChangeMode.EAGER);
		input.addKeyPressListener(Key.ENTER, _ -> sendCommand());
		input.addKeyDownListener(Key.ARROW_UP, _ -> showCommand(historyPosition - 1));
		input.addKeyDownListener(Key.ARROW_DOWN, _ -> showCommand(historyPosition + 1));
		sendButton.addThemeVariants(ButtonVariant.PRIMARY);
		Div inputRow = new Div(input, sendButton);
		inputRow.addClassName("server-console-input");

		Anchor exportLink = new Anchor((DownloadHandler) this::exportLog, AttachmentType.DOWNLOAD, "");
		exportLink.addClassName("server-console-export");
		exportLink.add(exportButton);
		exportButton.setTabIndex(-1);

		Div consoleTab = new Div(createOutput(consoleLines), inputRow);
		consoleTab.addClassName("server-console-tab");
		Div logsTab = new Div(createOutput(logLines), exportLink);
		logsTab.addClassName("server-console-tab");
		TabSheet tabs = new TabSheet();
		tabs.addThemeVariants(TabSheetVariant.NO_PADDING);
		tabs.add("Console", consoleTab);
		tabs.add("Logs", logsTab);

		addClassName("server-console");
		add(title, tabs);
	}

	public void update(ServerState state) {
		boolean containerChanged = server != null && !Objects.equals(server.getContainerId(), state.server().getContainerId());
		server = state.server();
		input.setEnabled(state.ready());
		input.setPlaceholder(state.ready() ? "Enter a command" : "Commands work when the server is running");
		sendButton.setEnabled(state.ready());
		exportButton.setEnabled(server.getContainerId() != null);

		boolean started = state.running() && !running;
		running = state.running();
		if ((started || containerChanged) && isAttached()) {
			openLog(UI.getCurrent());
		}
	}

	public void refresh() {
		if (running && logEnded.get()) {
			openLog(UI.getCurrent());
		}
	}

	@Override
	protected void onAttach(AttachEvent event) {
		openLog(event.getUI());
	}

	@Override
	protected void onDetach(DetachEvent event) {
		closeLog();
	}

	private void openLog(UI ui) {
		closeLog();
		consoleLines.removeAll();
		logLines.removeAll();
		if (server.getContainerId() == null) {
			return;
		}

		Queue<String> waitingLines = new ConcurrentLinkedQueue<>();
		AtomicBoolean updateScheduled = new AtomicBoolean();
		AtomicBoolean ended = new AtomicBoolean();
		logEnded = ended;
		logRegistration = consoleService.followLog(server, line -> {
			waitingLines.add(line);
			if (updateScheduled.compareAndSet(false, true)) {
				try {
					ui.access(() -> {
						updateScheduled.set(false);
						for (String next = waitingLines.poll(); next != null; next = waitingLines.poll()) {
							addLine(logLines, next);
							if (consoleService.isMinecraftMessage(next)) {
								addLine(consoleLines, next).addClassName(ConsoleMessageType.of(next).getClassName());
							}
						}
					});
				} catch (UIDetachedException ignored) {}
			}
		}, () -> ended.set(true));
	}

	private void closeLog() {
		if (logRegistration != null) {
			logRegistration.remove();
			logRegistration = null;
		}
	}

	private Div createOutput(Div lines) {
		Div output = new Div(lines);
		output.addClassName("server-console-output");
		return output;
	}

	private void exportLog(DownloadEvent event) throws IOException {
		event.setFileName(server.getName() + "-" + LocalDateTime.now().format(FILE_DATE) + ".log");
		event.setContentType("text/plain; charset=utf-8");
		try (PrintWriter writer = new PrintWriter(event.getOutputStream(), false, StandardCharsets.UTF_8)) {
			consoleService.exportLog(server, writer::println);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException(e);
		}
	}

	private Div addLine(Div lines, String text) {
		Div line = new Div(text);
		lines.add(line);
		if (lines.getComponentCount() > MAX_LINES) {
			lines.remove(lines.getComponentAt(0));
		}
		return line;
	}

	private void showCommand(int position) {
		if (position < 0 || position > history.size()) {
			return;
		}
		if (historyPosition == history.size()) {
			draft = input.getValue();
		}
		historyPosition = position;
		input.setValue(position == history.size() ? draft : history.get(position));
	}

	private void sendCommand() {
		String command = input.getValue().strip().replaceFirst("^/", "");
		if (command.isEmpty()) {
			return;
		}

		if (history.isEmpty() || !history.getLast().equals(command)) {
			history.add(command);
		}
		historyPosition = history.size();
		input.clear();
		input.focus();
		addLine(consoleLines, "> " + command).addClassName("server-console-input-command");
		UI ui = UI.getCurrent();
		consoleService.sendCommand(server, command).whenComplete((response, error) -> ui.access(() -> {
			if (error != null) {
				Throwable cause = error.getCause() == null ? error : error.getCause();
				addLine(consoleLines, "Could not run the command: " + cause.getMessage()).addClassName("server-console-error");
			} else {
				response.lines().forEach(line -> addLine(consoleLines, line));
			}
		}));
	}
}
