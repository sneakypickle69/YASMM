package com.daniel.components.addons;

import com.daniel.components.server.ServerActions;
import com.daniel.components.server.ServerState;
import com.daniel.models.AddonType;
import com.daniel.models.Server;
import com.daniel.services.create.ModrinthService;
import com.daniel.services.server.ServerAddonService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;

public class ServerAddonDialog extends Dialog {
	private final Server server;
	private final AddonType type;
	private final ServerAddonService addonService;
	private final ServerActions actions;
	private final AddonPicker picker;

	public ServerAddonDialog(ServerState state, AddonType type, ModrinthService modrinthService,
							 ServerAddonService addonService, ServerActions actions) {
		this.server = state.server();
		this.type = type;
		this.addonService = addonService;
		this.actions = actions;
		picker = new AddonPicker(type, modrinthService, addonService.getInstalledFiles(server, type));
		picker.setMinecraftVersion(server.getVersion());

		setHeaderTitle(type.getTitle() + " of " + server.getName());
		setWidth("64rem");
		add(picker);

		Button applyButton = new Button("Apply", _ -> apply());
		applyButton.addThemeVariants(ButtonVariant.PRIMARY);
		getFooter().add(new Button("Cancel", _ -> close()), applyButton);
	}

	private void apply() {
		boolean running = actions.getState(server).running();
		if (picker.isLoading()) {
			Notification.show("Some " + type.getFolder() + " are still loading, try again in a moment.");
		} else if (!picker.isChanged()) {
			Notification.show("Nothing was changed");
			close();
		} else if (running || !picker.getRemovedFiles().isEmpty()) {
			confirm(running);
		} else {
			save(false);
		}
	}

	private void confirm(boolean running) {
		ConfirmDialog dialog = new ConfirmDialog();
		Checkbox deleteDataCheckbox = new Checkbox("Also delete their config files and saved data");
		deleteDataCheckbox.setHelperText("This can't be undone.");
		dialog.setHeader(running ? "Restart the server?" : "Remove " + type.getFolder() + "?");
		if (!picker.getRemovedFiles().isEmpty()) {
			dialog.add(new Paragraph("These " + type.getFolder() + " get deleted: " + String.join(", ", picker.getRemovedFiles())));
			if (type == AddonType.MOD) {
				dialog.add(new Paragraph("Blocks and items from deleted mods can disappear from the world."));
			} else {
				dialog.add(deleteDataCheckbox);
			}
		}
		if (running) {
			dialog.add(new Paragraph("The server has to restart to apply the changes. All players get disconnected."));
		}
		dialog.setCancelable(true);
		dialog.setConfirmText(running ? "Restart" : "Remove");
		dialog.setConfirmButtonTheme(picker.getRemovedFiles().isEmpty() ? "primary" : "error primary");
		dialog.addConfirmListener(_ -> save(deleteDataCheckbox.getValue()));
		dialog.open();
	}

	private void save(boolean deletePluginData) {
		close();
		actions.update(server, () -> addonService.update(server, type, picker.getFiles(), picker.getUploads(),
				picker.getRemovedFiles(), deletePluginData));
	}
}
