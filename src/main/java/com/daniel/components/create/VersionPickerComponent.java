package com.daniel.components.create;

import com.daniel.services.create.VersionPickerService;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.listbox.ListBox;

public class VersionPickerComponent extends ListBox<String> {

    public VersionPickerComponent(ServerSoftware serverSoftware) {
        addClassName("version-picker");
        setItems(VersionPickerService.getVersions(serverSoftware));
        
    }
}
