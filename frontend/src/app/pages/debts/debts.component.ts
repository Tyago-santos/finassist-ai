import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { Debt, DebtSimulation, DebtSummary } from '../../core/models';
import { formatBRL, formatDate, todayISO } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { ProgressBarComponent } from '../../shared/progress-bar.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-debts',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, ProgressBarComponent, EmptyStateComponent],
  templateUrl: './debts.component.html',
  styleUrl: './debts.component.scss'
})
export class DebtsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly debts = signal<Debt[]>([]);
  readonly summary = signal<DebtSummary | null>(null);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly modalOpen = signal(false);
  readonly editing = signal<Debt | null>(null);
  readonly payOpen = signal(false);
  readonly payingDebt = signal<Debt | null>(null);
  readonly paying = signal(false);
  readonly simulateOpen = signal(false);
  readonly simulatingDebt = signal<Debt | null>(null);
  readonly simulating = signal(false);
  readonly simulation = signal<DebtSimulation | null>(null);

  readonly formatBRL = formatBRL;
  readonly formatDate = formatDate;

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    creditor: [''],
    originalAmount: [0, [Validators.required, Validators.min(0.01)]],
    outstandingAmount: [0, [Validators.required, Validators.min(0)]],
    interestRate: [0, [Validators.min(0)]],
    installments: [1, [Validators.required, Validators.min(1)]],
    installmentAmount: [0, [Validators.min(0)]],
    dueDate: [''],
    status: ['ACTIVE']
  });

  readonly payForm = this.fb.nonNullable.group({
    amount: [0, [Validators.required, Validators.min(0.01)]],
    paidAt: [todayISO()],
    note: ['']
  });

  readonly simulateForm = this.fb.nonNullable.group({
    extraMonthly: [0, [Validators.min(0)]]
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.debts().subscribe({
      next: data => {
        this.debts.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as dívidas.');
      }
    });
    this.api.debtSummary().subscribe({
      next: data => this.summary.set(data),
      error: () => undefined
    });
  }

  openCreate(): void {
    this.editing.set(null);
    this.form.reset({
      name: '', creditor: '', originalAmount: 0, outstandingAmount: 0, interestRate: 0,
      installments: 1, installmentAmount: 0, dueDate: '', status: 'ACTIVE'
    });
    this.modalOpen.set(true);
  }

  openEdit(debt: Debt): void {
    this.editing.set(debt);
    this.form.reset({
      name: debt.name,
      creditor: debt.creditor ?? '',
      originalAmount: debt.originalAmount,
      outstandingAmount: debt.outstandingAmount,
      interestRate: debt.interestRate,
      installments: debt.installments,
      installmentAmount: debt.installmentAmount ?? 0,
      dueDate: debt.dueDate ?? '',
      status: debt.status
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
    const payload = {
      ...raw,
      originalAmount: Number(raw.originalAmount),
      outstandingAmount: Number(raw.outstandingAmount),
      interestRate: Number(raw.interestRate),
      installments: Number(raw.installments),
      installmentAmount: Number(raw.installmentAmount),
      dueDate: raw.dueDate || null
    };
    const editing = this.editing();
    const request = editing ? this.api.updateDebt(editing.id, payload) : this.api.createDebt(payload);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(editing ? 'Dívida atualizada.' : 'Dívida cadastrada.');
        this.load();
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar a dívida.');
      }
    });
  }

  openPay(debt: Debt): void {
    this.payingDebt.set(debt);
    this.payForm.reset({
      amount: debt.installmentAmount ?? debt.outstandingAmount,
      paidAt: todayISO(),
      note: ''
    });
    this.payOpen.set(true);
  }

  pay(): void {
    const debt = this.payingDebt();
    if (!debt || this.payForm.invalid) {
      this.payForm.markAllAsTouched();
      return;
    }
    this.paying.set(true);
    const raw = this.payForm.getRawValue();
    this.api.payDebt(debt.id, {
      amount: Number(raw.amount),
      paidAt: raw.paidAt || null,
      note: raw.note || null
    }).subscribe({
      next: () => {
        this.paying.set(false);
        this.payOpen.set(false);
        this.toast.notify('Pagamento registrado.');
        this.load();
      },
      error: response => {
        this.paying.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível registrar o pagamento.');
      }
    });
  }

  openSimulate(debt: Debt): void {
    this.simulatingDebt.set(debt);
    this.simulation.set(null);
    this.simulateForm.reset({ extraMonthly: 0 });
    this.simulateOpen.set(true);
  }

  simulate(): void {
    const debt = this.simulatingDebt();
    if (!debt) return;
    this.simulating.set(true);
    this.api.simulateDebt(debt.id, Number(this.simulateForm.controls.extraMonthly.value)).subscribe({
      next: result => {
        this.simulation.set(result);
        this.simulating.set(false);
      },
      error: () => {
        this.simulating.set(false);
        this.toast.error('Não foi possível simular a quitação.');
      }
    });
  }

  remove(debt: Debt): void {
    if (!confirm(`Excluir a dívida "${debt.name}"?`)) return;
    this.api.deleteDebt(debt.id).subscribe({
      next: () => {
        this.toast.notify('Dívida excluída.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível excluir a dívida.')
    });
  }

  paidPercentage(debt: Debt): number {
    if (!debt.originalAmount) return 0;
    return Math.min(100, (Number(debt.paidAmount) / Number(debt.originalAmount)) * 100);
  }

  statusLabel(status: string): string {
    return status === 'PAID' ? 'Quitada' : 'Ativa';
  }
}
