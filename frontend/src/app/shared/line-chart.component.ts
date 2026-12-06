import { Component, Input, computed, signal } from '@angular/core';
import { MonthlyPoint } from '../core/models';
import { formatBRL, formatCompact } from '../core/format';

interface ChartPoint { x: number; y: number; value: number; label: string; }

@Component({
  selector: 'app-line-chart',
  standalone: true,
  template: `
    <svg viewBox="0 0 720 300" class="line-chart" role="img" aria-label="Evolução de receitas e despesas">
      <defs>
        <linearGradient id="incomeArea" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#48d890" stop-opacity="0.28"/>
          <stop offset="100%" stop-color="#48d890" stop-opacity="0"/>
        </linearGradient>
      </defs>

      @for (line of grid(); track $index) {
        <line [attr.x1]="56" [attr.x2]="704" [attr.y1]="line.y" [attr.y2]="line.y"
              stroke="rgba(255,255,255,.07)" stroke-dasharray="3 6"/>
        <text x="8" [attr.y]="line.y + 4" class="axis-label">{{ line.label }}</text>
      }

      <path [attr.d]="incomeArea()" fill="url(#incomeArea)"/>
      <path [attr.d]="incomePath()" fill="none" stroke="#48d890" stroke-width="3"
            stroke-linecap="round" stroke-linejoin="round"/>
      <path [attr.d]="expensePath()" fill="none" stroke="#9fb8ae" stroke-width="2.5"
            stroke-linecap="round" stroke-linejoin="round"/>

      @for (point of incomePoints(); track $index) {
        <circle [attr.cx]="point.x" [attr.cy]="point.y" r="4.5" fill="#0b1714" stroke="#48d890" stroke-width="3">
          <title>{{ point.label }} · Receitas {{ money(point.value) }}</title>
        </circle>
      }
      @for (point of expensePoints(); track $index) {
        <circle [attr.cx]="point.x" [attr.cy]="point.y" r="3.5" fill="#0b1714" stroke="#9fb8ae" stroke-width="2.5">
          <title>{{ point.label }} · Despesas {{ money(point.value) }}</title>
        </circle>
      }

      @for (label of labels(); track $index) {
        <text [attr.x]="label.x" y="288" text-anchor="middle" class="axis-label month-label">{{ label.text }}</text>
      }
    </svg>
  `
})
export class LineChartComponent {
  @Input({ required: true }) set points(value: MonthlyPoint[]) {
    this.pointsSignal.set(value ?? []);
  }
  private pointsSignal = signal<MonthlyPoint[]>([]);

  readonly money = formatBRL;

  private readonly geometry = computed(() => {
    const points = this.pointsSignal();
    const left = 56, right = 704, top = 18, bottom = 262;
    const maxValue = Math.max(1000, ...points.flatMap(p => [Number(p.income), Number(p.expense)]));
    const step = maxValue > 6000 ? 2000 : maxValue > 3000 ? 1000 : 500;
    const max = Math.ceil(maxValue / step) * step;
    const y = (value: number) => top + (1 - value / max) * (bottom - top);
    const x = (index: number) => points.length <= 1 ? (left + right) / 2
      : left + index * ((right - left) / (points.length - 1));
    return { points, left, right, top, bottom, max, step, y, x };
  });

  readonly grid = computed(() => {
    const { max, step, y } = this.geometry();
    const lines = [];
    for (let value = 0; value <= max; value += step) {
      lines.push({ y: y(value), label: value === 0 ? 'R$ 0' : formatCompact(value) });
    }
    return lines;
  });

  readonly incomePoints = computed<ChartPoint[]>(() => {
    const { points, x, y } = this.geometry();
    return points.map((p, i) => ({ x: x(i), y: y(Number(p.income)), value: Number(p.income), label: p.label }));
  });

  readonly expensePoints = computed<ChartPoint[]>(() => {
    const { points, x, y } = this.geometry();
    return points.map((p, i) => ({ x: x(i), y: y(Number(p.expense)), value: Number(p.expense), label: p.label }));
  });

  readonly incomePath = computed(() => smoothPath(this.incomePoints()));
  readonly expensePath = computed(() => smoothPath(this.expensePoints()));

  readonly incomeArea = computed(() => {
    const path = smoothPath(this.incomePoints());
    const points = this.incomePoints();
    if (!points.length) return '';
    return `${path} L ${points[points.length - 1].x} 262 L ${points[0].x} 262 Z`;
  });

  readonly labels = computed(() => {
    const { points, x } = this.geometry();
    return points.map((p, i) => ({ x: x(i), text: p.label }));
  });
}

function smoothPath(points: ChartPoint[]): string {
  if (!points.length) return '';
  if (points.length === 1) return `M ${points[0].x} ${points[0].y}`;
  let path = `M ${points[0].x} ${points[0].y}`;
  for (let i = 1; i < points.length; i++) {
    const previous = points[i - 1];
    const current = points[i];
    const mid = (previous.x + current.x) / 2;
    path += ` C ${mid} ${previous.y}, ${mid} ${current.y}, ${current.x} ${current.y}`;
  }
  return path;
}
