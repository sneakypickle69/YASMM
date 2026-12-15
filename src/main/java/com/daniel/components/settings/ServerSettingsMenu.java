package com.daniel.components.settings;

import com.daniel.models.MinecraftDifficulties;
import com.daniel.models.MinecraftGamemodes;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.NumberField;

public class ServerSettingsMenu extends TabSheet {
	public ServerSettingsMenu() {
		Tab world = new Tab("World");
		add(world, createWorldTabContent());

		Tab server = new Tab("Server");
		add(server, createServerTabContent());
	}

	private VerticalLayout createWorldTabContent() {
		VerticalLayout layout = new VerticalLayout();

		ComboBox<String> gamemodeBox = new ComboBox<>("Gamemode", MinecraftGamemodes.getAllGamemodes());
		gamemodeBox.setValue(MinecraftGamemodes.SURVIVAL.getName());

		ComboBox<String> difficultyBox = new ComboBox<>("Difficulty", MinecraftDifficulties.getAllDifficulties());
		difficultyBox.setValue(MinecraftDifficulties.NORMAL.getName());

		layout.add(
				gamemodeBox,
				difficultyBox,
				createIntegerFieldComponent("Render Distance", 3, 32, 10),
				createIntegerFieldComponent("Simulation Distance", 3, 32, 10)
		);
		return layout;
	}

	private VerticalLayout createServerTabContent() {
		VerticalLayout layout = new VerticalLayout();

		NumberField memoryPicker = createIntegerFieldComponent("Memory", 0.5, 64, 2);
		memoryPicker.setStep(0.5);
		Div memorySuffix = new Div("GB");
		memoryPicker.setSuffixComponent(memorySuffix);

		layout.add(memoryPicker);

		return layout;
	}

	private NumberField createIntegerFieldComponent(String title, double min, double max, double value) {
		NumberField numberField = new NumberField(title);
		numberField.setMin(min);
		numberField.setMax(max);
		numberField.setValue(value);
		numberField.setStepButtonsVisible(true);
		return numberField;
	}
}
