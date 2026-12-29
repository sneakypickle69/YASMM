package com.daniel.components.settings;

import com.daniel.components.create.ServerSoftware;
import com.daniel.components.create.ServerSoftwarePicker;
import com.daniel.components.create.VersionPicker;
import com.daniel.models.MinecraftDifficulties;
import com.daniel.models.MinecraftGamemodes;
import com.daniel.utils.paths.PathUtils;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

public class ServerSettingsMenu extends TabSheet {
	private final HashMap<String, String> settings;
	private IntegerField portField;
	private TextField dataPathField;
	private ServerIconUpload iconUpload;

	public ServerSettingsMenu() {
		settings = new HashMap<>();
		settings.put("EULA", "TRUE");

		Tab general = new Tab("General");
		add(general, createGeneralTabContent());

		Tab world = new Tab("World");
		add(world, createWorldTabContent());

		Tab docker = new Tab("Docker");
		add(docker, createDockerTabContent());
	}

	private VerticalLayout createGeneralTabContent() {
		VerticalLayout layout = new VerticalLayout();

		layout.add(createPickerComponents());
		layout.add(createMemoryField());

		iconUpload = new ServerIconUpload();
		layout.add(iconUpload);

		return layout;
	}

	private HorizontalLayout createPickerComponents() {
		ServerSoftware defaultSoftware = ServerSoftware.VANILLA;

		ServerSoftwarePicker serverSoftwarePicker = new ServerSoftwarePicker(defaultSoftware);
		VersionPicker versionPicker = new VersionPicker(defaultSoftware);

		settings.put("TYPE", String.valueOf(serverSoftwarePicker.getValue()));
		settings.put("VERSION", versionPicker.getValue());

		addSoftwarePickerListener(serverSoftwarePicker, versionPicker);

		return new HorizontalLayout(serverSoftwarePicker, versionPicker);
	}

	private void addSoftwarePickerListener(ServerSoftwarePicker softwarePicker, VersionPicker versionPicker) {
		softwarePicker.addClickListener(_ -> {
			versionPicker.updateServerSoftware(softwarePicker.getSelectedSoftware(), versionPicker.getValue());
			settings.put("TYPE", String.valueOf(softwarePicker.getValue()));
			settings.put("VERSION", versionPicker.getValue());
		});

		versionPicker.addClickListener(_ -> settings.put("VERSION", versionPicker.getValue()));
	}

	private VerticalLayout createWorldTabContent() {
		VerticalLayout layout = new VerticalLayout();

		ComboBox<String> gamemodeBox = new ComboBox<>("Gamemode", MinecraftGamemodes.getAllGamemodes());
		MinecraftGamemodes defaultGamemode = MinecraftGamemodes.SURVIVAL;
		gamemodeBox.setValue(defaultGamemode.getName());
		settings.put("MODE", String.valueOf(defaultGamemode.getValue()));
		gamemodeBox.addValueChangeListener(event ->
                settings.put("MODE",
                        String.valueOf(MinecraftGamemodes.valueOf(event.getValue().toUpperCase()).getValue())
                )
        );

		ComboBox<String> difficultyBox = new ComboBox<>("Difficulty", MinecraftDifficulties.getAllDifficulties());
		MinecraftDifficulties defaultDifficulty = MinecraftDifficulties.NORMAL;
		difficultyBox.setValue(defaultDifficulty.getName());
		settings.put("DIFFICULTY", String.valueOf(defaultDifficulty.getValue()));
		difficultyBox.addValueChangeListener(event ->
                settings.put("DIFFICULTY",
                        String.valueOf(MinecraftDifficulties.valueOf(event.getValue().toUpperCase()).getValue())
                )
		);

		NumberField renderDistanceField = createIntegerFieldComponent("Render Distance", 3, 32, 10);
		settings.put("VIEW_DISTANCE", String.valueOf((int) Math.round(renderDistanceField.getValue())));
		renderDistanceField.addValueChangeListener(event ->
				settings.put("VIEW_DISTANCE", String.valueOf((int) Math.round(event.getValue()))));

		NumberField simulationDistanceField = createIntegerFieldComponent("Simulation Distance", 3, 32, 10);
		settings.put("SIMULATION_DISTANCE", String.valueOf((int) Math.round(simulationDistanceField.getValue())));
		simulationDistanceField.addValueChangeListener(event ->
				settings.put("SIMULATION_DISTANCE", String.valueOf((int) Math.round(event.getValue()))));

		layout.add(
				gamemodeBox,
				difficultyBox,
				renderDistanceField,
				simulationDistanceField
		);
		return layout;
	}

	private VerticalLayout createDockerTabContent() {
		VerticalLayout layout = new VerticalLayout();

		portField = createPortField();
		dataPathField = createDataPathField();
		layout.add(portField, dataPathField);

		return layout;
	}

	private IntegerField createPortField() {
		IntegerField field = new IntegerField("Port:");
		field.addClassName("port-text-field");
		field.setTooltipText("It is not recommended to change this number, unless you know what you are doing.");
		field.setValueChangeMode(ValueChangeMode.EAGER);
		return field;
	}

	private TextField createDataPathField() {
		TextField field = new TextField("Server Data Path:");
		field.addClassName("data-path-text-field");
		field.setPlaceholder(PathUtils.getDefaultDataPath());
		field.setTooltipText("A folder named after the server is created inside this folder. Leave empty to use the default folder.");
		field.setValueChangeMode(ValueChangeMode.EAGER);
		return field;
	}

	private NumberField createMemoryField() {
		NumberField memoryPicker = createIntegerFieldComponent("Memory", 0.5, 64, 2);
		memoryPicker.setStep(0.5);
		Div memorySuffix = new Div("GB");
		memoryPicker.setSuffixComponent(memorySuffix);
		settings.put("MEMORY", (int) Math.round(memoryPicker.getValue() * 1024) + "M");

		memoryPicker.addValueChangeListener(event ->
				settings.put("MEMORY", (int) Math.round(event.getValue() * 1024) + "M"));

		return memoryPicker;
	}

	private NumberField createIntegerFieldComponent(String title, double min, double max, double value) {
		NumberField numberField = new NumberField(title);
		numberField.setMin(min);
		numberField.setMax(max);
		numberField.setValue(value);
		numberField.setStepButtonsVisible(true);
		return numberField;
	}



	public IntegerField getPortField() {
		return portField;
	}

	public TextField getDataPathField() {
		return dataPathField;
	}

	public Optional<byte[]> getIcon() {
		return iconUpload.getIcon();
	}

	public String getVersion() {
		return settings.get("VERSION");
	}

	public List<String> getEnvironmentVariables() {
		return settings.entrySet().stream()
				.map(e -> e.getKey() + "=" + e.getValue())
				.toList();
	}
}
