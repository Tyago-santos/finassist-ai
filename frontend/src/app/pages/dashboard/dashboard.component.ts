import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Dashboard, Goal, MonthlyPoint } from '../../core/models';
import { firstDayOfMonthISO, formatBRL, formatDate, greeting, percent } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { LineChartComponent } from '../../shared/line-chart.component';
import { DonutChartComponent } from '../../shared/donut-chart.component';
import { ProgressBarComponent } from '../../shared/progress-bar.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

type PeriodKey = 'current' | 'last' | '3m' | '6m';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    RouterLink, ReactiveFormsModule, IconComponent, LineChartComponent, DonutChartComponent,
    ProgressBarComponent, EmptyStateComponent
  ],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss'
})
export class DashboardComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly dashboard = signal<Dashboard | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly period = signal<PeriodKey>('current');
  readonly askControl = new FormControl('', { nonNullable: true });

  readonly greeting = greeting();
  readonly formatBRL = formatBRL;
  readonly formatDate = formatDate;
  readonly percent = percent;

  readonly topGoal = computed<Goal | null>(() => this.dashboard()?.goals?.[0] ?? null);
  readonly evolution = computed<MonthlyPoint[]>(() => this.dashboard()?.evolution ?? []);

  readonly periods: { key: PeriodKey; label: string }[] = [
    { key: 'current', label: 'Este mês' },
    { key: 'last', label: 'Mês anterior' },
    { key: '3m', label: 'Últimos 3 meses' },
    { key: '6m', label: 'Últimos 6 meses' }
  ];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    const { month, months } = this.periodParams();
    this.api.dashboard(month, months).subscribe({
      next: data => {
        this.dashboard.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Não foi possível carregar o dashboard. Tente novamente.');
      }
    });
  }

  changePeriod(key: PeriodKey): void {
    this.period.set(key);
    this.load();
  }

  ask(): void {
    const question = this.askControl.value.trim();
    this.router.navigate(['/assistant'], { queryParams: question ? { q: question } : {} });
  }

  askSuggestion(question: string): void {
    this.router.navigate(['/assistant'], { queryParams: { q: question } });
  }

  changeClass(value: number, invert = false): string {
    const positive = invert ? value <= 0 : value >= 0;
    return positive ? 'positive' : 'negative';
  }

  goalIcon(goal: Goal): string {
    const name = goal.name.toLowerCase();
    if (name.includes('viagem')) return '🏖️';
    if (name.includes('carro') || name.includes('moto')) return '🚗';
    if (name.includes('casa') || name.includes('apart')) return '🏡';
    if (name.includes('reserva') || name.includes('emerg')) return '🛟';
    return '🎯';
  }

  private periodParams(): { month: string; months: number } {
    const now = new Date();
    switch (this.period()) {
      case 'last': {
        const previous = new Date(now.getFullYear(), now.getMonth() - 1, 1);
        return {
          month: `${previous.getFullYear()}-${String(previous.getMonth() + 1).padStart(2, '0')}-01`,
          months: 6
        };
      }
      case '3m':
        return { month: firstDayOfMonthISO(), months: 3 };
      case '6m':
        return { month: firstDayOfMonthISO(), months: 6 };
      default:
        return { month: firstDayOfMonthISO(), months: 6 };
    }
  }
}
