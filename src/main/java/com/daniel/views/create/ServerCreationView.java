package com.daniel.views.create;

import com.daniel.components.create.ServerSoftware;
import com.daniel.components.create.ServerSoftwarePicker;
import com.daniel.components.create.VersionPicker;
import com.daniel.components.settings.ServerSettingsMenu;
import com.daniel.utils.ports.PortUtils;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;

@Route("create")
@StyleSheet("views/server-creation-view.css")
public class ServerCreationView extends VerticalLayout {
    public ServerCreationView() {
		ServerSettingsMenu settingsMenu = new ServerSettingsMenu();
		Button button = new Button("Settings", _ -> settingsMenu.open());

        add(createServerNameTextField(), createPortTextField(), createPickerComponents(), button);
    }

    private HorizontalLayout createPickerComponents() {
        ServerSoftware defaultSoftware = ServerSoftware.VANILLA;

        ServerSoftwarePicker serverSoftwarePicker = new ServerSoftwarePicker(defaultSoftware);
        VersionPicker versionPicker = new VersionPicker(defaultSoftware);

        addSoftwarePickerListener(serverSoftwarePicker, versionPicker);

        return new HorizontalLayout(serverSoftwarePicker, versionPicker);
    }

    private void addSoftwarePickerListener(ServerSoftwarePicker softwarePicker, VersionPicker versionPicker) {
		softwarePicker.addClickListener(_ -> versionPicker.updateServerSoftware(softwarePicker.getSelectedSoftware(), versionPicker.getValue()));
    }

    private TextField createServerNameTextField() {
        TextField textField = new TextField(getTranslation("views.create.server-name"));
		String validRegex = "[a-zA-Z0-9][a-zA-Z0-9_.-]+";

		textField.addClassName("server-name-text-field");
		textField.setRequired(true);
		textField.setPattern(validRegex);
		textField.setPlaceholder(getTranslation("components.create.server-name.placeholder"));
		textField.setValueChangeMode(ValueChangeMode.EAGER);
		textField.addValueChangeListener(event -> {
			if (event.getValue().contains(" ")) {
				textField.setErrorMessage(getTranslation("components.create.validator.server-name.no-space"));
			} else if (!event.getValue().substring(0, 1).matches("[a-zA-Z0-9]"))  {
				textField.setErrorMessage(getTranslation("components.create.validator.server-name.no-special-character"));
			} else if (event.getValue().length() == 1) {
				textField.setErrorMessage(getTranslation("components.create.validator.server-name.min-two-characters"));
			} else {
				textField.setErrorMessage(getTranslation("components.create.validator.server-name.only-specific-characters"));
			}
		});

		return textField;
    }

	private TextField createPortTextField() {
		TextField textField = new TextField(getTranslation("views.create.port"));

		textField.addClassName("port-text-field");
		textField.setRequired(true);
		textField.setValue(String.valueOf(PortUtils.findFreePort()));
		textField.setTooltipText(getTranslation("components.create.port.tooltip"));

		return textField;
	}
}
