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

import java.util.Arrays;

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

		return layout;
	}
}
