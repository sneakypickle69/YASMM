package com.daniel.views.overview;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

@Menu(title = "Overview", icon = "icons/globe.svg", order = 0)
@Route("")
@PageTitle("Overview")
public class OverviewView extends VerticalLayout {
    public OverviewView() {

    }
}
