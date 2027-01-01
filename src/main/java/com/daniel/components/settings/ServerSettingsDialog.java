package com.daniel.components.settings;

import com.daniel.components.server.ServerActions;
import com.daniel.components.server.ServerState;
import com.daniel.models.Server;
import com.daniel.services.server.ServerControlService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

import java.io.IOException;
import java.lang.module.ModuleDescriptor.Version;
import java.util.Map;

@StyleSheet("views/server-creation-view.css")
@StyleSheet("components/server-settings-dialog.css")
public class ServerSettingsDialog extends Dialog {
	private static final String RESTART_TEXT = "The server has to restart to apply the changes. All players get disconnected.";

	private final Server server;
	private final ServerControlService controlService;
	private final ServerActions actions;
	private final Map<String, String> currentSettings;
	private final ServerSettingsMenu settingsMenu;

	public ServerSettingsDialog(ServerState state, ServerControlService controlService, ServerActions actions) {
		this.server = state.server();
		this.controlService = controlService;
		this.actions = actions;
		currentSettings = controlService.getSettings(server);
		settingsMenu = new ServerSettingsMenu(server, currentSettings, controlService.getIcon(server));
		settingsMenu.addClassName("server-settings-menu");

		addClassName("server-settings-dialog");
		setHeaderTitle("Settings of " + server.getName());
		setWidth("42rem");
		add(settingsMenu);

		Button applyButton = new Button("Apply", _ -> apply());
		applyButton.addThemeVariants(ButtonVariant.PRIMARY);
		getFooter().add(new Button("Cancel", _ -> close()), applyButton);
	}

	private void apply() {
		if (!settingsMenu.isValid()) {
			showError("Some settings are not valid. Check the fields marked in red.");
			return;
		}

		boolean settingsChanged = settingsMenu.getSettings().entrySet().stream()
				.anyMatch(setting -> !setting.getValue().equals(currentSettings.get(setting.getKey())));
		boolean containerChanged = settingsChanged || settingsMenu.getPortField().getValue() != server.getPort();
		if (!containerChanged && settingsMenu.getIcon().isEmpty()) {
			Notification.show("Nothing was changed");
			close();
		} else if (isChanged("VERSION") || isChanged("TYPE")) {
			confirmCriticalChange();
		} else if (containerChanged && isRunning()) {
			confirmRestart();
		} else {
			save(containerChanged);
		}
	}

	private void confirmCriticalChange() {
		ConfirmDialog dialog = createConfirmDialog("Are you sure?", "Change anyway", "error primary");
		dialog.add(new Paragraph("You are changing this server from " + describe(currentSettings) + " to " + describe(settingsMenu.getSettings()) + "."));
		dialog.add(new Paragraph(isDowngrade()
				? "Minecraft does not support opening a world in an older version. The world can get corrupted or the server may not start at all."
				: "The world gets converted when the server starts. It can get corrupted, and you can't simply go back afterwards."));
		dialog.add(new Paragraph(new Span("Make a backup of this folder first: "), new Span(server.getDataPath())));
		if (isRunning()) {
			dialog.add(new Paragraph(RESTART_TEXT));
		}
		dialog.open();
	}

	private void confirmRestart() {
		ConfirmDialog dialog = createConfirmDialog("Restart the server?", "Restart", "primary");
		dialog.add(new Paragraph(RESTART_TEXT));
		dialog.open();
	}

	private ConfirmDialog createConfirmDialog(String title, String confirmText, String confirmTheme) {
		ConfirmDialog dialog = new ConfirmDialog();
		dialog.setHeader(title);
		dialog.setCancelable(true);
		dialog.setConfirmText(confirmText);
		dialog.setConfirmButtonTheme(confirmTheme);
		dialog.addConfirmListener(_ -> save(true));
		return dialog;
	}

	private boolean isRunning() {
		return actions.getState(server).running();
	}

	private void save(boolean containerChanged) {
		try {
			if (settingsMenu.getIcon().isPresent()) {
				controlService.saveIcon(server, settingsMenu.getIcon().get());
			}
		} catch (IOException e) {
			showError("Could not save the server icon.");
			return;
		}

		close();
		if (containerChanged) {
			actions.update(server, settingsMenu.getPortField().getValue(), settingsMenu.getImage(), settingsMenu.getEnvironmentVariables());
		} else {
			Notification.show("Saved the icon. Minecraft shows it after the next start of the server.")
					.addThemeVariants(NotificationVariant.SUCCESS);
		}
	}

	private boolean isChanged(String setting) {
		return !settingsMenu.getSettings().get(setting).equals(currentSettings.get(setting));
	}

	private boolean isDowngrade() {
		String currentVersion = currentSettings.get("VERSION");
		return currentVersion != null && Version.parse(settingsMenu.getVersion()).compareTo(Version.parse(currentVersion)) < 0;
	}

	private String describe(Map<String, String> settings) {
		String type = settings.getOrDefault("TYPE", "VANILLA");
		return type.charAt(0) + type.substring(1).toLowerCase() + " " + settings.getOrDefault("VERSION", "(unknown version)");
	}

	private void showError(String message) {
		Notification.show(message, 10000, Notification.Position.BOTTOM_START).addThemeVariants(NotificationVariant.ERROR);
	}
}
