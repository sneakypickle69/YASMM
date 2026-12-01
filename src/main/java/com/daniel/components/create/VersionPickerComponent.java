package com.daniel.components.create;

import com.daniel.services.create.VersionPickerService;
import com.vaadin.flow.component.html.Div;

public class VersionPickerComponent extends Div {
    VersionPickerService versionPickerService = new VersionPickerService();

    public VersionPickerComponent() {
        addClassName("version-picker");
        getStyle().setBackgroundColor("red");

    }
}
