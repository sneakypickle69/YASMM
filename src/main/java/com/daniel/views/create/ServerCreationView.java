package com.daniel.views.create;

import com.daniel.components.create.ServerSoftware;
import com.daniel.components.create.ServerSoftwarePicker;
import com.daniel.components.create.VersionPicker;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Route;

@Route("create")
@StyleSheet("views/server-creation-view.css")
public class ServerCreationView extends VerticalLayout {
    public ServerCreationView() {
        add(createTextArea(), createPickerComponents());
    }

    private HorizontalLayout createPickerComponents() {
        ServerSoftware defaultSoftware = ServerSoftware.VANILLA;

        ServerSoftwarePicker serverSoftwarePicker = new ServerSoftwarePicker(defaultSoftware);
        VersionPicker versionPicker = new VersionPicker(defaultSoftware);

        addSoftwarePickerListener(serverSoftwarePicker, versionPicker);

        return new HorizontalLayout(serverSoftwarePicker, versionPicker);
    }

    private void addSoftwarePickerListener(ServerSoftwarePicker softwarePicker, VersionPicker versionPicker) {
        softwarePicker.addClickListener(event -> {
            versionPicker.updateServerSoftware(softwarePicker.getSelectedSoftware());
        });
    }

    private TextArea createTextArea() {
        TextArea textArea = new TextArea("Server name");

        return textArea;
    }
}
