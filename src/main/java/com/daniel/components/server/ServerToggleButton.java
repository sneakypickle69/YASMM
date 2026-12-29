package com.daniel.components.server;

import com.daniel.models.ServerStatus;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;

public class ServerToggleButton extends Button {
	public ServerToggleButton(ServerState state, Runnable toggleAction) {
		boolean stoppable = state.running() || state.startQueued();
		setIcon(stoppable ? VaadinIcon.STOP.create() : VaadinIcon.PLAY.create());
		addThemeVariants(ButtonVariant.PRIMARY, stoppable ? ButtonVariant.ERROR : ButtonVariant.SUCCESS);
		setEnabled(!state.busy() && state.status() != ServerStatus.FAILED && (state.running() || !state.folderMissing()));
		setTooltipText(getDescription(state));
		setAriaLabel(getDescription(state));
		addClickListener(_ -> toggleAction.run());
	}

	private static String getDescription(ServerState state) {
		if (state.startQueued()) {
			return "Cancel automatic start";
		}
		if (state.status() == ServerStatus.CREATING) {
			return "Start as soon as it's created";
		}
		return state.running() ? "Stop" : "Start";
	}
}
