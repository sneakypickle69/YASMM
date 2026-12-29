import { init, use } from 'echarts/core';
import { GaugeChart } from 'echarts/charts';
import { SVGRenderer } from 'echarts/renderers';

use([GaugeChart, SVGRenderer]);

class UsageRing extends HTMLElement {
	#chart;
	#value = 0;

	get value() {
		return this.#value;
	}

	set value(value) {
		this.#value = value ?? 0;
		this.#chart?.setOption({ series: [{ data: [{ value: this.#value }] }] });
	}

	connectedCallback() {
		this.#chart = init(this, null, { renderer: 'svg', width: 145, height: 145 });
		this.#chart.setOption({
			series: [{
				type: 'gauge',
				silent: true,
				radius: '100%',
				startAngle: 270,
				endAngle: -90,
				min: 0,
				max: 100,
				pointer: { show: false },
				axisTick: { show: false },
				splitLine: { show: false },
				axisLabel: { show: false },
				detail: { show: false },
				axisLine: { lineStyle: { width: 10, color: [[1, 'rgba(128, 128, 128, 0.25)']] } },
				progress: { show: true, width: 10, roundCap: true, itemStyle: { color: '#2b7fd4' } },
				data: [{ value: this.#value }]
			}]
		});
	}

	disconnectedCallback() {
		this.#chart?.dispose();
		this.#chart = undefined;
	}
}

customElements.define('usage-ring', UsageRing);
