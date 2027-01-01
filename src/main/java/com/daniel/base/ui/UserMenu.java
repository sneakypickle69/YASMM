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

		MenuItem colorThemeItem = addItem(createContent(VaadinIcon.USER, "Admin")).getSubMenu()
				.addItem(createContent(VaadinIcon.PALETTE, "Color theme"));
		colorThemeItem.addClassName("user-menu-parent");
		for (ColorTheme theme : ColorTheme.values()) {
			MenuItem item = colorThemeItem.getSubMenu().addItem(createContent(theme.getIcon(), theme.getTitle()), _ -> selectTheme(theme));
			item.setCheckable(true);
			themeItems.put(theme, item);
		}

		showTheme(ColorTheme.getSaved());
	}

	private Span createContent(VaadinIcon icon, String text) {
		Span content = new Span(icon.create(), new Span(text));
		content.addClassName("user-menu-content");
		return content;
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
