package com.daniel.views.create;

import com.daniel.components.create.ServerSoftware;
import com.daniel.components.create.ServerSoftwarePicker;
import com.daniel.components.create.VersionPicker;
import com.daniel.utils.ports.PortUtils;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;

@Route("create")
@StyleSheet("views/server-creation-view.css")
public class ServerCreationView extends VerticalLayout {
    public ServerCreationView() {
        add(createServerNameTextField(), createPortTextField(), createPickerComponents());
    }

    private HorizontalLayout createPickerComponents() {
        ServerSoftware defaultSoftware = ServerSoftware.VANILLA;

        ServerSoftwarePicker serverSoftwarePicker = new ServerSoftwarePicker(defaultSoftware);
        VersionPicker versionPicker = new VersionPicker(defaultSoftware);

        addSoftwarePickerListener(serverSoftwarePicker, versionPicker);

        return new HorizontalLayout(serverSoftwarePicker, versionPicker);
    }

    private void addSoftwarePickerListener(ServerSoftwarePicker softwarePicker, VersionPicker versionPicker) {
        softwarePicker.addClickListener(_ -> versionPicker.updateServerSoftware(softwarePicker.getSelectedSoftware()));
    }

    private TextField createServerNameTextField() {
        TextField textField = new TextField("Server name:");

		textField.addClassName("server-name-text-field");
		textField.setPattern("[a-zA-Z0-9][a-zA-Z0-9_.-]+");
		textField.setPlaceholder("MyAwesomeServer");

		return textField;
    }

	private TextField createPortTextField() {
		TextField textField = new TextField("Port:");

		textField.addClassName("port-text-field");
		textField.setValue(String.valueOf(PortUtils.findFreePort()));

		return textField;
	}
}
