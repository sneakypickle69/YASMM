package com.daniel.components.create;

import com.daniel.services.create.VersionPickerService;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.listbox.ListBox;

import java.util.List;

@StyleSheet("components/picker-components.css")
public class VersionPicker extends Div {
    private ServerSoftware serverSoftware;
	private ListBox<String> mcVersionPicker;
    private final VersionPickerService service = new VersionPickerService();

    public VersionPicker(ServerSoftware serverSoftware) {
        this.serverSoftware = serverSoftware;

        addClassName("picker");

        render(null);
    }

    private void render(String selectedVersion) {
        removeAll();

        add(createHeaderComponent(), createListBoxComponent(selectedVersion));
    }

    private Span createHeaderComponent() {
        Span header = new Span("Minecraft version");
        header.addClassName("picker-header");
        return header;
    }

    private ListBox<String> createListBoxComponent(String selectedVersion) {
		List<String> versions = service.getMcVersions(serverSoftware);
        //todo Find out why this gets called multiple times and how to make cache persistent on page refresh
	    mcVersionPicker = new ListBox<>();

		mcVersionPicker.setItems(versions);
        mcVersionPicker.addClassName("picker-list-box");

		if (selectedVersion != null && !selectedVersion.isEmpty() && versions.contains(selectedVersion)) {
			mcVersionPicker.setValue(selectedVersion);
		} else {
			mcVersionPicker.setValue(versions.getFirst());
		}

        return mcVersionPicker;
    }

    public void updateServerSoftware(ServerSoftware serverSoftware, String selectedVersion) {
        this.serverSoftware = serverSoftware;
        render(selectedVersion);
    }

	public String getValue() {
		return mcVersionPicker.getValue();
	}
}
