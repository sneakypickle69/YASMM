package com.daniel.components.server;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Span;

import java.util.ArrayList;
import java.util.List;

@StyleSheet("components/server-badge.css")
public class ServerBadge extends Span {
	private ServerBadge(String text) {
		super(text);
		addClassName("server-badge");
	}

	public static List<ServerBadge> createBadges(ServerState state) {
		List<ServerBadge> badges = new ArrayList<>();
		if (state.server().getVersion() != null) {
			badges.add(new ServerBadge(state.server().getVersion()));
		}
		if (state.updating()) {
			ServerBadge badge = new ServerBadge("Updating...");
			badge.addClassName("server-badge-starting");
			badges.add(badge);
		} else if (state.stopping()) {
			ServerBadge badge = new ServerBadge("Stopping...");
			badge.addClassName("server-badge-stopping");
			badges.add(badge);
		} else if (state.starting()) {
			ServerBadge badge = new ServerBadge("Starting...");
			badge.addClassName("server-badge-starting");
			badges.add(badge);
		}
		return badges;
	}
}
