package com.daniel.views.create;

import com.daniel.components.create.ServerSoftware;
import com.daniel.components.create.ServerSoftwarePicker;
import com.daniel.components.create.VersionPickerComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Route;

@Route("create")
public class ServerCreationView extends VerticalLayout {
    public ServerCreationView() {
        add(createTextArea(), createPickerComponents());
    }

    private HorizontalLayout createPickerComponents() {
        ServerSoftware defaultSoftware = ServerSoftware.VANILLA;

        ServerSoftwarePicker serverSoftwarePicker = new ServerSoftwarePicker(defaultSoftware);
        VersionPickerComponent versionPicker = new VersionPickerComponent(defaultSoftware);

        addSoftwarePickerListener(serverSoftwarePicker, versionPicker);

        return new HorizontalLayout(serverSoftwarePicker, versionPicker);
    }

    private void addSoftwarePickerListener(ServerSoftwarePicker softwarePicker, VersionPickerComponent versionPickerComponent) {
        softwarePicker.addClickListener(event -> {
            versionPickerComponent.updateServerSoftware(softwarePicker.getSelectedSoftware());
        });
    }

    private TextArea createTextArea() {
        TextArea textArea = new TextArea("Server name");

        return textArea;
    }
}
