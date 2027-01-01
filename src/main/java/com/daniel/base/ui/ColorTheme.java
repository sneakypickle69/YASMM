package com.daniel.base.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.page.ColorScheme;
import com.vaadin.flow.server.VaadinRequest;
import jakarta.servlet.http.Cookie;

import java.util.Arrays;
import java.util.Optional;

public enum ColorTheme {
	AUTO("Auto", VaadinIcon.ADJUST, ColorScheme.Value.LIGHT_DARK),
	LIGHT("Light", VaadinIcon.SUN_O, ColorScheme.Value.LIGHT),
	DARK("Dark", VaadinIcon.MOON_O, ColorScheme.Value.DARK);

	private static final String COOKIE_NAME = "yasmm-color-theme";

	private final String title;
	private final VaadinIcon icon;
	private final ColorScheme.Value colorScheme;

	ColorTheme(String title, VaadinIcon icon, ColorScheme.Value colorScheme) {
		this.title = title;
		this.icon = icon;
		this.colorScheme = colorScheme;
	}

	public String getTitle() {
		return title;
	}

	public VaadinIcon getIcon() {
		return icon;
	}

	public void apply() {
		UI.getCurrent().getPage().setColorScheme(colorScheme);
	}

	public void save() {
		UI.getCurrent().getPage().executeJs("document.cookie = $0 + '=' + $1 + '; path=/; max-age=31536000; samesite=lax'", COOKIE_NAME, name());
	}

	public static ColorTheme getSaved() {
		Cookie[] cookies = Optional.ofNullable(VaadinRequest.getCurrent()).map(VaadinRequest::getCookies).orElse(new Cookie[0]);
		return Arrays.stream(cookies)
				.filter(cookie -> cookie.getName().equals(COOKIE_NAME))
				.flatMap(cookie -> Arrays.stream(values()).filter(theme -> theme.name().equals(cookie.getValue())))
				.findFirst()
				.orElse(AUTO);
	}
}
