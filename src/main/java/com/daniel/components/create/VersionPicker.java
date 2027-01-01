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
    private Runnable valueChangeListener = () -> {};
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
        Span header = new Span("Minecraft Version:");
        header.addClassName("picker-header");
        return header;
    }

    private ListBox<String> createListBoxComponent(String selectedVersion) {
		List<String> versions = service.getMcVersions(serverSoftware);
        //todo Find out how to make cache persistent on page refresh
	    mcVersionPicker = new ListBox<>();

		mcVersionPicker.setItems(versions);
        mcVersionPicker.addClassName("picker-list-box");

		if (selectedVersion != null && !selectedVersion.isEmpty() && versions.contains(selectedVersion)) {
			mcVersionPicker.setValue(selectedVersion);
			mcVersionPicker.getElement().executeJs("setTimeout(() => this.querySelector('[selected]')?.scrollIntoView({block: 'nearest'}), 200)");
		} else {
			mcVersionPicker.setValue(versions.getFirst());
		}

        mcVersionPicker.addValueChangeListener(_ -> valueChangeListener.run());

        return mcVersionPicker;
    }

    public void setValueChangeListener(Runnable listener) {
        valueChangeListener = listener;
    }

    public void updateServerSoftware(ServerSoftware serverSoftware, String selectedVersion) {
        this.serverSoftware = serverSoftware;
        render(selectedVersion);
    }

	public String getValue() {
		return mcVersionPicker.getValue();
	}
}
