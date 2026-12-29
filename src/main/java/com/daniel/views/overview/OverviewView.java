package com.daniel.views.overview;

import com.daniel.views.create.ServerCreationView;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;

@Menu(title = "Overview", icon = "icons/globe.svg", order = 0)
@Route("")
public class OverviewView extends VerticalLayout {
    public OverviewView() {
        Button createButton = new Button("Create", VaadinIcon.PLUS.create(), _ -> UI.getCurrent().navigate(ServerCreationView.class));

        add(createButton);
    }
}
