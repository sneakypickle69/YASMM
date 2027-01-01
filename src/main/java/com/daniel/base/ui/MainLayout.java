package com.daniel.base.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.avatar.AvatarVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.server.menu.MenuConfiguration;
import com.vaadin.flow.server.menu.MenuEntry;

@Layout
public final class MainLayout extends AppLayout {

    MainLayout() {
        setPrimarySection(Section.DRAWER);
        addToDrawer(createApplicationHeader(), createApplicationDrawer());
        addToNavbar(createTopBar());
    }

    private Component createTopBar() {
        DrawerToggle menuToggle = new DrawerToggle();
        menuToggle.setAriaLabel("Show or hide the menu");
        menuToggle.setTooltipText("Show or hide the menu");

        Div topBar = new Div(menuToggle, new UserMenu());
        topBar.addClassName("top-bar");
        return topBar;
    }

    private Component createApplicationHeader() {
        Avatar appLogo = new Avatar("YASMM");
        appLogo.addClassName("app-logo");
        appLogo.addThemeVariants(AvatarVariant.AURA_FILLED, AvatarVariant.XSMALL);

        Span appName = new Span("YASMM");
        appName.addClassName("app-name");

        Span appDescription = new Span("Yet Another Server Manager for Minecraft");
        appDescription.addClassName("app-description");

        HorizontalLayout logoAndName = new HorizontalLayout(appLogo, appName);
        VerticalLayout header = new VerticalLayout(logoAndName, appDescription);
        header.setMaxWidth("15rem");
        header.setAlignItems(FlexComponent.Alignment.START);
        header.setPadding(true);
        return header;
    }

    private Component createApplicationDrawer() {
        Scroller scroller = new Scroller(createSideNav());
        scroller.addThemeVariants(ScrollerVariant.OVERFLOW_INDICATORS);
        return scroller;
    }

    private SideNav createSideNav() {
        SideNav nav = new SideNav();
        nav.setMinWidth(200, Unit.PIXELS);
        MenuConfiguration.getMenuEntries().forEach(entry -> nav.addItem(createSideNavItem(entry)));
        return nav;
    }

    private SideNavItem createSideNavItem(MenuEntry menuEntry) {
        if (menuEntry.icon() != null) {
            Component icon = null;
            if (menuEntry.icon().contains(".svg")) {
                icon = new SvgIcon(menuEntry.icon());
            } else {
                icon = new Icon(menuEntry.icon());
            }
            return new SideNavItem(menuEntry.title(), menuEntry.menuClass(), icon);
        } else {
            return new SideNavItem(menuEntry.title(), menuEntry.menuClass());
        }
    }
}
