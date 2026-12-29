package com.daniel.components.overview;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dependency.NpmPackage;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

import java.util.Locale;

public class UsageRing extends Div {
	private final Ring ring = new Ring();
	private final Span percentLabel = new Span("–");

	public UsageRing(String title) {
		addClassName("usage-ring");
		percentLabel.addClassName("usage-ring-percent");

		Div chart = new Div(ring, percentLabel);
		chart.addClassName("usage-ring-chart");
		add(new Span(title), chart);
	}

	public void setPercent(double percent) {
		ring.getElement().setProperty("value", percent);
		percentLabel.setText(String.format(Locale.ROOT, "%.1f%%", percent));
		percentLabel.getElement().setAttribute("level", getLevel(percent));
	}

	private String getLevel(double percent) {
		if (percent >= 80) {
			return "high";
		}
		return percent >= 40 ? "medium" : "low";
	}

	@Tag("usage-ring")
	@NpmPackage(value = "echarts", version = "6.1.0")
	@JsModule("./usage-ring.js")
	private static class Ring extends Component {}
}
