package com.daniel.views.create;

import com.daniel.components.create.ServerSoftware;
import com.daniel.components.create.VersionPickerComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

@Route("create")
public class ServerCreationView extends VerticalLayout {
    public ServerCreationView() {
        VersionPickerComponent versionPicker = new VersionPickerComponent(ServerSoftware.VANILLA);
        add(versionPicker);
    }
}
