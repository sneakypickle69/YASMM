package com.daniel.components.settings;

import com.daniel.models.MinecraftDifficulties;
import com.daniel.models.MinecraftGamemodes;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.IntegerField;

public class ServerSettingsMenu extends Dialog {
	public ServerSettingsMenu() {
		createHeader();

		add(createTabComponent());
	}

	private void createHeader() {
		setHeaderTitle("Settings");

		Button closeButton = new Button(VaadinIcon.CLOSE.create(), _ -> close());

		getHeader().add(closeButton);
	}

	private TabSheet createTabComponent() {
		TabSheet tabSheet = new TabSheet();
		Tab world = new Tab("World");
		tabSheet.add(world, createWorldTabContent());

		return tabSheet;
	}

	private VerticalLayout createWorldTabContent() {
		VerticalLayout layout = new VerticalLayout();

		ComboBox<String> gamemodeBox = new ComboBox<>("Gamemode", MinecraftGamemodes.getAllGamemodes());
		gamemodeBox.setValue(MinecraftGamemodes.SURVIVAL.getGamemodeName());

		ComboBox<String> difficultyBox = new ComboBox<>("Difficulty", MinecraftDifficulties.getAllDifficulties());
		difficultyBox.setValue(MinecraftDifficulties.NORMAL.getDifficultyName());

		IntegerField renderDistanceField = new IntegerField("Render Distance");
		renderDistanceField.setMin(3);
		renderDistanceField.setMax(32);
		renderDistanceField.setValue(10);
		renderDistanceField.setStepButtonsVisible(true);

		IntegerField simulationDistanceField = new IntegerField("Simulation Distance");
		simulationDistanceField.setMin(3);
		simulationDistanceField.setMax(32);
		simulationDistanceField.setValue(10);
		simulationDistanceField.setStepButtonsVisible(true);

		layout.add(gamemodeBox, difficultyBox, renderDistanceField, simulationDistanceField);
		return layout;
	}
}
