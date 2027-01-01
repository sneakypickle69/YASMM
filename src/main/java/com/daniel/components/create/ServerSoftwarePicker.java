package com.daniel.components.create;

import com.daniel.services.create.ServerSoftwarePickerService;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.listbox.ListBox;

@StyleSheet("components/picker-components.css")
public class ServerSoftwarePicker extends Div {
    private ListBox<String> softwarePicker;

    public ServerSoftwarePicker(ServerSoftware software) {
        addClassName("picker");

        render();

        setSelectedSoftware(software);
    }

    private void render() {
        removeAll();

        add(createHeaderComponent(), createListBoxComponent());
    }

    private Span createHeaderComponent() {
        Span header = new Span("Server Software:");
        header.addClassName("picker-header");
        return header;
    }

    private ListBox<String> createListBoxComponent() {
        softwarePicker = new ListBox<>();

        softwarePicker.setItems(ServerSoftwarePickerService.getAvailableServerSoftware());

        softwarePicker.addClassName("picker-list-box");

        return softwarePicker;
    }

    public void addValueChangeListener(Runnable listener) {
        softwarePicker.addValueChangeListener(_ -> listener.run());
    }

    public ServerSoftware getValue() {
        return ServerSoftware.getByValue(softwarePicker.getValue());
    }

    public ServerSoftware getSelectedSoftware() {
        return ServerSoftware.getByValue(softwarePicker.getValue());
    }

    public void setSelectedSoftware(ServerSoftware software) {
        softwarePicker.setValue(software.getSoftwareName());
    }
}
