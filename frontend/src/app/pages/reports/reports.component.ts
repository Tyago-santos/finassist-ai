import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { MonthlyReport } from '../../core/models';
import { firstDayOfMonthISO, formatBRL, formatMonth, percent } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-reports',
  standalone: true,
  imports: [FormsModule, IconComponent, EmptyStateComponent],
  templateUrl: './reports.component.html',
  styleUrl: './reports.component.scss'
})
export class ReportsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);

  readonly report = signal<MonthlyReport | null>(null);
  readonly loading = signal(true);
  readonly exporting = signal(false);
  readonly month = signal(firstDayOfMonthISO().substring(0, 7));

  readonly formatBRL = formatBRL;
  readonly percent = percent;
  readonly formatMonth = formatMonth;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.report(`${this.month()}-01`).subscribe({
      next: data => {
        this.report.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar o relatório.');
      }
    });
  }

  changeMonth(value: string): void {
    this.month.set(value);
    this.load();
  }

  export(): void {
    this.exporting.set(true);
    const from = `${this.month()}-01`;
    const [year, month] = this.month().split('-').map(Number);
    const to = new Date(year, month, 0).toISOString().substring(0, 10);
    this.api.exportCsv(from, to).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `finassist-${this.month()}.csv`;
        link.click();
        URL.revokeObjectURL(url);
        this.exporting.set(false);
        this.toast.notify('Relatório exportado em CSV.');
      },
      error: () => {
        this.exporting.set(false);
        this.toast.error('Não foi possível exportar o relatório.');
      }
    });
  }

  barWidth(value: number): number {
    const max = Math.max(...(this.report()?.categories.map(category => Number(category.percentage)) ?? [100]));
    return max === 0 ? 0 : Math.max(3, (Number(value) / max) * 100);
  }

  changeClass(value: number, invert = false): string {
    const positive = invert ? value <= 0 : value >= 0;
    return positive ? 'positive' : 'negative';
  }
}
