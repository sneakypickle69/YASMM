package com.daniel.components.create;

import com.daniel.services.create.VersionPickerService;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.listbox.ListBox;

@StyleSheet("components/picker-components.css")
public class VersionPickerComponent extends Div {
    private ServerSoftware serverSoftware;

    public VersionPickerComponent(ServerSoftware serverSoftware) {
        this.serverSoftware = serverSoftware;

        addClassName("picker");

        render();
    }

    private void render() {
        removeAll();

        add(createHeaderComponent(), createListBoxComponent());
    }

    private Span createHeaderComponent() {
        Span header = new Span("Minecraft version");
        header.addClassName("picker-header");
        return header;
    }

    private ListBox<String> createListBoxComponent() {
        ListBox<String> versionPicker = new ListBox<>();
        versionPicker.setItems(VersionPickerService.getMcVersions(serverSoftware));

        versionPicker.addClassName("picker-list-box");

        return versionPicker;
    }

    public void updateServerSoftware(ServerSoftware serverSoftware) {
        this.serverSoftware = serverSoftware;
        render();
    }
}
