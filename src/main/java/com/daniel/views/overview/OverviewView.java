package com.daniel.views.overview;

import com.daniel.components.overview.ResourceOverview;
import com.daniel.components.overview.ServerList;
import com.daniel.components.server.ServerActions;
import com.daniel.repositories.ServerRepository;
import com.daniel.services.server.ServerControlService;
import com.daniel.services.server.ServerSyncService;
import com.daniel.services.stats.ResourceStatsService;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;

@Menu(title = "Overview", icon = "vaadin:grid-big", order = 0)
@Route("")
public class OverviewView extends VerticalLayout {
    public OverviewView(ServerRepository serverRepository, ServerControlService controlService, ResourceStatsService statsService,
                        ServerSyncService syncService, ServerActions actions) {
        add(new ResourceOverview(statsService), new ServerList(serverRepository, controlService, statsService, syncService, actions));
    }
}
