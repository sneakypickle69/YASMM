package com.daniel.components.create;

import com.daniel.services.create.ServerSoftwarePickerService;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.listbox.ListBox;

public class ServerSoftwarePicker extends Div {
    public ServerSoftwarePicker() {
        addClassName("picker");

        render();
    }

    private void render() {
        removeAll();

        add(createHeaderComponent(), createListBoxComponent());
    }

    private Span createHeaderComponent() {
        Span header = new Span("Server software");
        header.addClassName("picker-header");
        return header;
    }

    private ListBox<String> createListBoxComponent() {
        ListBox<String> versionPicker = new ListBox<>();

        versionPicker.setItems(ServerSoftwarePickerService.getAvailableServerSoftware());

        versionPicker.addClassName("picker-list-box");
        versionPicker.setSizeFull();

        return versionPicker;
    }
}
