package com.daniel.components.server;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.clipboard.Clipboard;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;

public class CopyAddressButton extends Button {
	public CopyAddressButton(String address) {
		super(VaadinIcon.COPY_O.create(), _ -> Notification.show("Copied %s to the clipboard".formatted(address)));
		setTooltipText("Copy IP");
		setAriaLabel("Copy IP");
		Clipboard.onClick(this).writeText(address);
	}
}
