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
        TextField textField = new TextField("Server Name:");
		String validRegex = "[a-zA-Z0-9][a-zA-Z0-9_.-]+";

		textField.addClassName("server-name-text-field");
		textField.setRequired(true);
		textField.setPattern(validRegex);
		textField.setPlaceholder("MyAwesomeServer");
		textField.setValueChangeMode(ValueChangeMode.EAGER);
		textField.addValueChangeListener(event -> {
			if (event.getValue().contains(" ")) {
				textField.setErrorMessage("Name cannot include space");
			} else if (!event.getValue().substring(0, 1).matches("[a-zA-Z0-9]"))  {
				textField.setErrorMessage("Name can't begin with a special character");
			} else if (event.getValue().length() == 1) {
				textField.setErrorMessage("Name must be at least two characters");
			} else {
				textField.setErrorMessage("Name should only contain letters, numbers or . - _");
			}
		});

		return textField;
    }

	private TextField createPortTextField() {
		TextField textField = new TextField("Port:");

		textField.addClassName("port-text-field");
		textField.setRequired(true);
		textField.setValue(String.valueOf(PortUtils.findFreePort()));
		textField.setTooltipText("It is not recommended to change this number, unless you know what you are doing.");

		return textField;
	}
}
