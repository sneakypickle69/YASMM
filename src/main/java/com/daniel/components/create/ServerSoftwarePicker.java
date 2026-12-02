package com.daniel.components.create;

import com.daniel.services.create.ServerSoftwarePickerService;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.listbox.ListBox;

public class ServerSoftwarePicker extends Div {
    private ListBox<String> softwarePicker;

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
        softwarePicker = new ListBox<>();

        softwarePicker.setItems(ServerSoftwarePickerService.getAvailableServerSoftware());

        softwarePicker.addClassName("picker-list-box");
        softwarePicker.setSizeFull();

        return softwarePicker;
    }

    public ServerSoftware getSelectedSoftware() {
        return ServerSoftware.getByValue(softwarePicker.getValue());
    }
}
