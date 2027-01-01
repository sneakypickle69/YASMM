package com.daniel.base.ui;

import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;

import java.util.EnumMap;
import java.util.Map;

public class UserMenu extends MenuBar {
	private final Map<ColorTheme, MenuItem> themeItems = new EnumMap<>(ColorTheme.class);

	public UserMenu() {
		addClassName("user-menu");
		addThemeVariants(MenuBarVariant.TERTIARY);

		Span content = new Span(VaadinIcon.USER.create(), new Span("Admin"));
		content.addClassName("user-menu-content");
		MenuItem colorThemeItem = addItem(content).getSubMenu().addItem("Color theme");
		for (ColorTheme theme : ColorTheme.values()) {
			MenuItem item = colorThemeItem.getSubMenu().addItem(theme.getTitle(), _ -> selectTheme(theme));
			item.setCheckable(true);
			themeItems.put(theme, item);
		}

		showTheme(ColorTheme.getSaved());
	}

	private void selectTheme(ColorTheme theme) {
		theme.save();
		showTheme(theme);
	}

	private void showTheme(ColorTheme theme) {
		theme.apply();
		themeItems.forEach((current, item) -> item.setChecked(current == theme));
	}
}
