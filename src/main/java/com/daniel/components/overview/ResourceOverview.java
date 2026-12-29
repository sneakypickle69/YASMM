package com.daniel.components.overview;

import com.daniel.services.stats.ResourceStatsService;
import com.daniel.services.stats.ResourceStatsService.NetworkUsage;
import com.daniel.services.stats.ResourceStatsService.SystemUsage;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.shared.Registration;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Map;

@StyleSheet("components/resource-overview.css")
public class ResourceOverview extends Div {
	private final ResourceStatsService statsService;
	private final UsageRing cpuRing = new UsageRing("CPU");
	private final UsageRing memoryRing = new UsageRing("RAM");
	private final Div networkCard = createCard();
	private final Div storageCard = createCard();
	private Registration statsRegistration;

	public ResourceOverview(ResourceStatsService statsService) {
		this.statsService = statsService;
		addClassName("resource-overview");

		Div content = new Div(
				cpuRing,
				memoryRing,
				createSection("Network", networkCard),
				createSection("Storage", storageCard)
		);
		content.addClassName("resource-overview-content");
		add(createHeader(), content);
	}

	@Override
	protected void onAttach(AttachEvent event) {
		UI ui = event.getUI();
		statsRegistration = statsService.addListener(() -> {
			try {
				ui.access(this::render);
			} catch (UIDetachedException ignored) {}
		});
		render();
	}

	@Override
	protected void onDetach(DetachEvent event) {
		statsRegistration.remove();
	}

	private Div createHeader() {
		Icon help = VaadinIcon.QUESTION_CIRCLE_O.create();
		help.addClassName("resource-overview-help");
		help.getElement().setAttribute("tabindex", "0");
		Tooltip.forComponent(help).setText("Shows the total resource consumption: CPU and RAM of the whole system, "
				+ "and the network traffic and storage of your servers.");

		Div header = new Div(new H3("Server Overview"), help);
		header.addClassName("resource-overview-header");
		return header;
	}

	private Div createSection(String title, Div card) {
		Div section = new Div(new Span(title), card);
		section.addClassName("resource-section");
		return section;
	}

	private Div createCard() {
		Div card = new Div(new Span("Loading..."));
		card.addClassName("resource-card");
		return card;
	}

	private void render() {
		SystemUsage system = statsService.getSystemUsage();
		if (system != null) {
			cpuRing.setPercent(system.cpuPercent());
			memoryRing.setPercent(system.memoryPercent());
		}

		NetworkUsage network = statsService.getNetworkUsage();
		if (network != null) {
			networkCard.removeAll();
			if (network.available()) {
				networkCard.add(
						createTrafficRow(VaadinIcon.ARROW_DOWN, "Download", network.downloadedBytes()),
						createTrafficRow(VaadinIcon.ARROW_UP, "Upload", network.uploadedBytes())
				);
			} else {
				networkCard.add(new Span("Docker is not reachable"));
			}
		}

		Map<String, Long> storage = statsService.getStorageUsage();
		if (storage != null) {
			storageCard.removeAll();
			if (storage.isEmpty()) {
				storageCard.add(new Span("No servers yet"));
			}
			storage.forEach((name, bytes) -> storageCard.add(new Span(name + ": " + formatBytes(bytes))));
		}
	}

	private Component createTrafficRow(VaadinIcon icon, String label, long bytes) {
		Span row = new Span(icon.create(), new Span(label + ": " + formatBytes(bytes)));
		row.addClassName("resource-traffic-row");
		return row;
	}

	private String formatBytes(long bytes) {
		DecimalFormat format = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT));
		double megabytes = bytes / 1_000_000.0;
		return megabytes >= 1000 ? format.format(megabytes / 1000) + " GB" : format.format(megabytes) + " MB";
	}
}
