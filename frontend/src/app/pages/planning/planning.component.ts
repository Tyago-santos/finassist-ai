import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import {
  EmergencyFund, JournalAnalysis, JournalEntry, PurchaseSimulation, Transaction
} from '../../core/models';
import { formatBRL, formatDate, percent } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ProgressBarComponent } from '../../shared/progress-bar.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

type PlanningTab = 'emergency' | 'purchases' | 'journal';

@Component({
  selector: 'app-planning',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ProgressBarComponent, EmptyStateComponent],
  templateUrl: './planning.component.html',
  styleUrl: './planning.component.scss'
})
export class PlanningComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly tab = signal<PlanningTab>('emergency');
  readonly formatBRL = formatBRL;
  readonly formatDate = formatDate;
  readonly percent = percent;

  readonly emergency = signal<EmergencyFund | null>(null);
  readonly emergencySaving = signal(false);
  readonly purchases = signal<PurchaseSimulation[]>([]);
  readonly purchasesLoading = signal(true);
  readonly purchaseResult = signal<PurchaseSimulation | null>(null);
  readonly purchaseSaving = signal(false);
  readonly journal = signal<JournalEntry[]>([]);
  readonly analysis = signal<JournalAnalysis | null>(null);
  readonly journalLoading = signal(true);
  readonly journalSaving = signal(false);
  readonly transactions = signal<Transaction[]>([]);

  readonly emergencyForm = this.fb.nonNullable.group({
    months: [6, [Validators.required, Validators.min(1), Validators.max(24)]],
    savedAmount: [0, [Validators.required, Validators.min(0)]]
  });

  readonly purchaseForm = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    amount: [0, [Validators.required, Validators.min(0.01)]],
    installments: [1, [Validators.required, Validators.min(1), Validators.max(360)]],
    targetDate: [''],
    paymentMethod: ['CASH'],
    monthlySaving: [0, [Validators.min(0)]]
  });

  readonly journalForm = this.fb.nonNullable.group({
    transactionId: [''],
    reason: [''],
    planned: [true],
    notes: ['']
  });

  ngOnInit(): void {
    this.loadEmergency();
    this.loadPurchases();
    this.loadJournal();
    this.api.transactions({ size: 50, sort: 'date,desc' }).subscribe({
      next: page => this.transactions.set(page.content),
      error: () => undefined
    });
  }

  setTab(tab: PlanningTab): void {
    this.tab.set(tab);
  }

  loadEmergency(): void {
    this.api.emergencyFund().subscribe({
      next: data => {
        this.emergency.set(data);
        this.emergencyForm.reset({ months: data.desiredMonths, savedAmount: data.savedAmount });
      },
      error: () => this.toast.error('Não foi possível carregar a reserva de emergência.')
    });
  }

  saveEmergency(): void {
    if (this.emergencyForm.invalid) {
      this.emergencyForm.markAllAsTouched();
      return;
    }
    this.emergencySaving.set(true);
    const raw = this.emergencyForm.getRawValue();
    this.api.updateEmergencyFund(Number(raw.months), Number(raw.savedAmount)).subscribe({
      next: data => {
        this.emergency.set(data);
        this.emergencySaving.set(false);
        this.toast.notify('Reserva de emergência atualizada.');
      },
      error: () => {
        this.emergencySaving.set(false);
        this.toast.error('Não foi possível atualizar a reserva.');
      }
    });
  }

  loadPurchases(): void {
    this.purchasesLoading.set(true);
    this.api.purchases().subscribe({
      next: data => {
        this.purchases.set(data);
        this.purchasesLoading.set(false);
      },
      error: () => {
        this.purchasesLoading.set(false);
        this.toast.error('Não foi possível carregar as simulações.');
      }
    });
  }

  simulatePurchase(): void {
    if (this.purchaseForm.invalid) {
      this.purchaseForm.markAllAsTouched();
      return;
    }
    const raw = this.purchaseForm.getRawValue();
    this.api.simulatePurchase({
      ...raw,
      amount: Number(raw.amount),
      installments: Number(raw.installments),
      monthlySaving: Number(raw.monthlySaving),
      targetDate: raw.targetDate || null
    }).subscribe({
      next: result => this.purchaseResult.set(result),
      error: response => this.toast.error(response.error?.message ?? 'Não foi possível simular a compra.')
    });
  }

  savePurchase(): void {
    const result = this.purchaseResult();
    if (!result) return;
    this.purchaseSaving.set(true);
    const raw = this.purchaseForm.getRawValue();
    this.api.savePurchase({
      ...raw,
      amount: Number(raw.amount),
      installments: Number(raw.installments),
      monthlySaving: Number(raw.monthlySaving),
      targetDate: raw.targetDate || null
    }).subscribe({
      next: () => {
        this.purchaseSaving.set(false);
        this.purchaseResult.set(null);
        this.toast.notify('Plano de compra salvo.');
        this.loadPurchases();
      },
      error: () => {
        this.purchaseSaving.set(false);
        this.toast.error('Não foi possível salvar o plano.');
      }
    });
  }

  deletePurchase(plan: PurchaseSimulation): void {
    if (!plan.planId) return;
    this.api.deletePurchase(plan.planId).subscribe({
      next: () => {
        this.toast.notify('Plano removido.');
        this.loadPurchases();
      },
      error: () => this.toast.error('Não foi possível remover o plano.')
    });
  }

  loadJournal(): void {
    this.journalLoading.set(true);
    this.api.journal().subscribe({
      next: data => {
        this.journal.set(data);
        this.journalLoading.set(false);
      },
      error: () => {
        this.journalLoading.set(false);
        this.toast.error('Não foi possível carregar o diário.');
      }
    });
    this.api.journalAnalysis().subscribe({
      next: data => this.analysis.set(data),
      error: () => undefined
    });
  }

  saveJournal(): void {
    this.journalSaving.set(true);
    const raw = this.journalForm.getRawValue();
    this.api.createJournal({
      transactionId: raw.transactionId || null,
      reason: raw.reason || null,
      planned: raw.planned,
      notes: raw.notes || null
    }).subscribe({
      next: () => {
        this.journalSaving.set(false);
        this.journalForm.reset({ transactionId: '', reason: '', planned: true, notes: '' });
        this.toast.notify('Registro adicionado ao diário.');
        this.loadJournal();
      },
      error: response => {
        this.journalSaving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar o registro.');
      }
    });
  }

  deleteJournal(entry: JournalEntry): void {
    this.api.deleteJournal(entry.id).subscribe({
      next: () => {
        this.toast.notify('Registro removido.');
        this.loadJournal();
      },
      error: () => this.toast.error('Não foi possível remover o registro.')
    });
  }
}
