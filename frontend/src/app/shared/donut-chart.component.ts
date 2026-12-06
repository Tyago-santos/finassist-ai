import { Component, Input, computed, signal } from '@angular/core';
import { CategorySlice } from '../core/models';
import { formatBRL } from '../core/format';

@Component({
  selector: 'app-donut-chart',
  standalone: true,
  styleUrl: './donut-chart.component.scss',
  template: `
    <div class="donut-wrap">
      <svg viewBox="0 0 200 200" class="donut" role="img" aria-label="Despesas por categoria">
        <circle cx="100" cy="100" r="74" fill="none" stroke="rgba(255,255,255,.06)" stroke-width="24"/>
        @for (segment of segments(); track $index) {
          <circle cx="100" cy="100" r="74" fill="none"
                  [attr.stroke]="segment.color" stroke-width="24" stroke-linecap="butt"
                  [attr.stroke-dasharray]="segment.dash" [attr.stroke-dashoffset]="segment.offset"
                  transform="rotate(-90 100 100)">
            <title>{{ segment.name }} · {{ money(segment.value) }}</title>
          </circle>
        }
      </svg>
      <div class="donut-center">
        <strong>{{ money(total) }}</strong>
        <span>Total</span>
      </div>
    </div>
  `
})
export class DonutChartComponent {
  @Input({ required: true }) set data(value: CategorySlice[]) {
    this.dataSignal.set(value ?? []);
  }
  @Input() total = 0;
  private dataSignal = signal<CategorySlice[]>([]);

  readonly money = formatBRL;

  readonly segments = computed(() => {
    const data = this.dataSignal();
    const sum = data.reduce((acc, item) => acc + Number(item.total), 0);
    const circumference = 2 * Math.PI * 74;
    let offset = 0;
    return data.map(item => {
      const fraction = sum === 0 ? 0 : Number(item.total) / sum;
      const length = Math.max(0, fraction * circumference - 3);
      const segment = {
        name: item.name,
        value: Number(item.total),
        color: item.color,
        dash: `${length} ${circumference - length}`,
        offset: -offset
      };
      offset += fraction * circumference;
      return segment;
    });
  });
}
