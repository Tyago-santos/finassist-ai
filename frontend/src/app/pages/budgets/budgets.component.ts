import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { Budget, Category } from '../../core/models';
import { firstDayOfMonthISO, formatBRL, formatMonth, percent } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { ProgressBarComponent } from '../../shared/progress-bar.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-budgets',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, ProgressBarComponent, EmptyStateComponent],
  templateUrl: './budgets.component.html',
  styleUrl: './budgets.component.scss'
})
export class BudgetsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly budgets = signal<Budget[]>([]);
  readonly categories = signal<Category[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly modalOpen = signal(false);
  readonly editing = signal<Budget | null>(null);
  readonly month = signal(firstDayOfMonthISO().substring(0, 7));

  readonly formatBRL = formatBRL;
  readonly percent = percent;
  readonly formatMonth = formatMonth;
  readonly abs = Math.abs;

  readonly totalLimit = computed(() => this.budgets().reduce((sum, b) => sum + Number(b.limitAmount), 0));
  readonly totalUsed = computed(() => this.budgets().reduce((sum, b) => sum + Number(b.usedAmount), 0));
  readonly totalAvailable = computed(() => this.totalLimit() - this.totalUsed());

  readonly form = this.fb.nonNullable.group({
    categoryId: ['', [Validators.required]],
    referenceMonth: [firstDayOfMonthISO(), [Validators.required]],
    limitAmount: [0, [Validators.required, Validators.min(0.01)]],
    alert50: [true],
    alert80: [true],
    alert100: [true]
  });

  ngOnInit(): void {
    this.api.categories().subscribe(data => this.categories.set(data.filter(c => c.type === 'EXPENSE')));
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.budgets(`${this.month()}-01`).subscribe({
      next: data => {
        this.budgets.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar os orçamentos.');
      }
    });
  }

  changeMonth(value: string): void {
    this.month.set(value);
    this.load();
  }

  openCreate(): void {
    this.editing.set(null);
    this.form.reset({
      categoryId: '',
      referenceMonth: `${this.month()}-01`,
      limitAmount: 0,
      alert50: true,
      alert80: true,
      alert100: true
    });
    this.modalOpen.set(true);
  }

  openEdit(budget: Budget): void {
    this.editing.set(budget);
    this.form.reset({
      categoryId: budget.categoryId,
      referenceMonth: budget.referenceMonth,
      limitAmount: budget.limitAmount,
      alert50: budget.alert50,
      alert80: budget.alert80,
      alert100: budget.alert100
    });
    this.modalOpen.set(true);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const raw = this.form.getRawValue();
    const payload = { ...raw, limitAmount: Number(raw.limitAmount) };
    const editing = this.editing();
    const request = editing ? this.api.updateBudget(editing.id, payload) : this.api.createBudget(payload);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(editing ? 'Orçamento atualizado.' : 'Orçamento criado.');
        this.load();
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar o orçamento.');
      }
    });
  }

  remove(budget: Budget): void {
    if (!confirm(`Excluir o orçamento de ${budget.categoryName}?`)) return;
    this.api.deleteBudget(budget.id).subscribe({
      next: () => {
        this.toast.notify('Orçamento excluído.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível excluir o orçamento.')
    });
  }

  levelLabel(level: string): string {
    return level === 'OVER' ? 'Limite ultrapassado'
      : level === 'WARNING' ? 'Perto do limite'
        : level === 'ATTENTION' ? 'Metade utilizada' : 'Dentro do limite';
  }

  progressColor(budget: Budget): string {
    if (budget.alertLevel === 'OVER') return 'var(--red)';
    if (budget.alertLevel === 'WARNING') return 'var(--amber)';
    if (budget.alertLevel === 'ATTENTION') return 'var(--lime)';
    return 'var(--primary)';
  }

  badgeClass(level: string): string {
    return level === 'OVER' ? 'over' : level === 'WARNING' ? 'warning'
      : level === 'ATTENTION' ? 'attention' : 'ok';
  }
}
