package com.daniel.components.settings;

import com.daniel.components.create.ServerSoftware;
import com.daniel.components.create.ServerSoftwarePicker;
import com.daniel.components.create.VersionPicker;
import com.daniel.models.MinecraftDifficulties;
import com.daniel.models.MinecraftGamemodes;
import com.daniel.models.Server;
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

import java.lang.module.ModuleDescriptor.Version;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

public class ServerSettingsMenu extends TabSheet {
	private static final Map<String, String> DEFAULT_SETTINGS = Map.of(
			"EULA", "TRUE",
			"TYPE", ServerSoftware.VANILLA.name(),
			"MEMORY", "2048M",
			"MODE", String.valueOf(MinecraftGamemodes.SURVIVAL.getValue()),
			"DIFFICULTY", String.valueOf(MinecraftDifficulties.NORMAL.getValue()),
			"VIEW_DISTANCE", "10",
			"SIMULATION_DISTANCE", "10");

	private final Map<String, String> settings = new HashMap<>(DEFAULT_SETTINGS);
	private final List<NumberField> numberFields = new ArrayList<>();
	private ServerSoftwarePicker softwarePicker;
	private VersionPicker versionPicker;
	private IntegerField portField;
	private TextField dataPathField;
	private ServerIconUpload iconUpload;

	public ServerSettingsMenu() {
		this(Map.of(), Optional.empty());
	}

	public ServerSettingsMenu(Server server, Map<String, String> currentSettings, Optional<Path> currentIcon) {
		this(currentSettings, currentIcon);
		portField.setValue(server.getPort());
		portField.setMin(1);
		portField.setMax(65535);
		portField.setRequiredIndicatorVisible(true);
		dataPathField.setValue(server.getDataPath());
		dataPathField.setReadOnly(true);
		dataPathField.setTooltipText("The folder of an existing server can't be changed.");
	}

	private ServerSettingsMenu(Map<String, String> currentSettings, Optional<Path> currentIcon) {
		DEFAULT_SETTINGS.keySet().stream()
				.filter(currentSettings::containsKey)
				.forEach(key -> settings.put(key, currentSettings.get(key)));
		settings.put("VERSION", currentSettings.getOrDefault("VERSION", ""));
		iconUpload = new ServerIconUpload(currentIcon);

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

		layout.add(iconUpload);

		return layout;
	}

	private HorizontalLayout createPickerComponents() {
		ServerSoftware software = ServerSoftware.valueOf(settings.get("TYPE"));
		softwarePicker = new ServerSoftwarePicker(software);
		versionPicker = new VersionPicker(software);
		versionPicker.updateServerSoftware(software, settings.get("VERSION"));
		softwarePicker.addValueChangeListener(() ->
				versionPicker.updateServerSoftware(softwarePicker.getSelectedSoftware(), versionPicker.getValue()));
		return new HorizontalLayout(softwarePicker, versionPicker);
	}

	private VerticalLayout createWorldTabContent() {
		VerticalLayout layout = new VerticalLayout();

		ComboBox<String> gamemodeBox = new ComboBox<>("Gamemode", MinecraftGamemodes.getAllGamemodes());
		gamemodeBox.setValue(MinecraftGamemodes.getByValue(settings.get("MODE")).getName());
		gamemodeBox.addValueChangeListener(event -> {
			if (event.getValue() == null) {
				gamemodeBox.setValue(event.getOldValue());
			} else {
				settings.put("MODE", String.valueOf(MinecraftGamemodes.valueOf(event.getValue().toUpperCase()).getValue()));
			}
		});

		ComboBox<String> difficultyBox = new ComboBox<>("Difficulty", MinecraftDifficulties.getAllDifficulties());
		difficultyBox.setValue(MinecraftDifficulties.getByValue(settings.get("DIFFICULTY")).getName());
		difficultyBox.addValueChangeListener(event -> {
			if (event.getValue() == null) {
				difficultyBox.setValue(event.getOldValue());
			} else {
				settings.put("DIFFICULTY", String.valueOf(MinecraftDifficulties.valueOf(event.getValue().toUpperCase()).getValue()));
			}
		});

		NumberField renderDistanceField = createNumberField("Render Distance", 3, 32, Double.parseDouble(settings.get("VIEW_DISTANCE")),
				value -> settings.put("VIEW_DISTANCE", String.valueOf(Math.round(value))));
		NumberField simulationDistanceField = createNumberField("Simulation Distance", 3, 32, Double.parseDouble(settings.get("SIMULATION_DISTANCE")),
				value -> settings.put("SIMULATION_DISTANCE", String.valueOf(Math.round(value))));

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
		NumberField memoryField = createNumberField("Memory", 0.5, 64, parseMemory(settings.get("MEMORY")),
				value -> settings.put("MEMORY", Math.round(value * 1024) + "M"));
		memoryField.setStep(0.5);
		memoryField.setSuffixComponent(new Div("GB"));
		return memoryField;
	}

	private double parseMemory(String memory) {
		double amount = Double.parseDouble(memory.replaceAll("[^0-9.]", ""));
		return memory.toUpperCase().endsWith("G") ? amount : amount / 1024;
	}

	private NumberField createNumberField(String title, double min, double max, double value, Consumer<Double> valueListener) {
		NumberField numberField = new NumberField(title);
		numberField.setMin(min);
		numberField.setMax(max);
		numberField.setValue(value);
		numberField.setStepButtonsVisible(true);
		numberField.setRequiredIndicatorVisible(true);
		numberField.addValueChangeListener(event -> {
			if (event.getValue() != null) {
				valueListener.accept(event.getValue());
			}
		});
		numberFields.add(numberField);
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

	public void addVersionChangeListener(Runnable listener) {
		softwarePicker.addValueChangeListener(listener);
		versionPicker.setValueChangeListener(listener);
	}

	public ServerSoftware getSoftware() {
		return softwarePicker.getValue();
	}

	public String getVersion() {
		return versionPicker.getValue();
	}

	public String getImage() {
		Version version = Version.parse(getVersion());
		String tag = "java8";
		if (version.compareTo(Version.parse("26.1")) >= 0) {
			tag = "latest";
		} else if (version.compareTo(Version.parse("1.20.5")) >= 0) {
			tag = "java21";
		} else if (version.compareTo(Version.parse("1.17")) >= 0) {
			tag = "java17";
		} else if (getSoftware() == ServerSoftware.PURPUR && version.compareTo(Version.parse("1.16.5")) >= 0) {
			tag = "java11";
		}
		return "itzg/minecraft-server:" + tag;
	}

	public Map<String, String> getSettings() {
		settings.put("TYPE", softwarePicker.getValue().name());
		settings.put("VERSION", versionPicker.getValue());
		return settings;
	}

	public boolean isValid() {
		Integer port = portField.getValue();
		return port != null && port >= 1 && port <= 65535
				&& numberFields.stream().allMatch(field -> field.getValue() != null
						&& field.getValue() >= field.getMin() && field.getValue() <= field.getMax());
	}

	public List<String> getEnvironmentVariables() {
		return getSettings().entrySet().stream()
				.map(e -> e.getKey() + "=" + e.getValue())
				.toList();
	}
}
