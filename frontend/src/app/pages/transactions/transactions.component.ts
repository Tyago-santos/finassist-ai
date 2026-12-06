import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { Account, Category, ClassificationSuggestion, Transaction } from '../../core/models';
import { formatBRL, formatDate, firstDayOfMonthISO, todayISO } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-transactions',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, EmptyStateComponent],
  templateUrl: './transactions.component.html',
  styleUrl: './transactions.component.scss'
})
export class TransactionsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);

  readonly transactions = signal<Transaction[]>([]);
  readonly categories = signal<Category[]>([]);
  readonly accounts = signal<Account[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly page = signal(0);
  readonly totalElements = signal(0);
  readonly totalPages = signal(0);
  readonly size = 10;
  readonly modalOpen = signal(false);
  readonly editing = signal<Transaction | null>(null);
  readonly suggestion = signal<ClassificationSuggestion | null>(null);
  readonly classifying = signal(false);
  readonly aiText = signal('');

  readonly formatBRL = formatBRL;
  readonly formatDate = formatDate;
  readonly today = todayISO;

  readonly filters = this.fb.nonNullable.group({
    search: [''],
    type: [''],
    categoryId: [''],
    month: [firstDayOfMonthISO().substring(0, 7)]
  });

  readonly form = this.fb.nonNullable.group({
    description: ['', [Validators.required, Validators.maxLength(180)]],
    amount: [0, [Validators.required, Validators.min(0.01)]],
    type: ['EXPENSE', [Validators.required]],
    date: [todayISO(), [Validators.required]],
    accountId: ['', [Validators.required]],
    categoryId: [''],
    status: ['CONFIRMED'],
    notes: ['']
  });

  ngOnInit(): void {
    this.api.categories().subscribe(data => this.categories.set(data));
    this.api.accounts().subscribe(data => this.accounts.set(data));

    const search = this.route.snapshot.queryParamMap.get('search');
    if (search) {
      this.filters.controls.search.setValue(search);
    }
    this.load(0);
  }

  load(page = 0): void {
    this.loading.set(true);
    const { search, type, categoryId, month } = this.filters.getRawValue();
    const from = month ? `${month}-01` : undefined;
    const to = month ? lastDay(month) : undefined;
    this.api.transactions({
      search: search || undefined,
      type: type || undefined,
      categoryId: categoryId || undefined,
      from,
      to,
      page,
      size: this.size,
      sort: 'date,desc'
    }).subscribe({
      next: response => {
        this.transactions.set(response.content);
        this.page.set(response.page);
        this.totalElements.set(response.totalElements);
        this.totalPages.set(response.totalPages);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as transações.');
      }
    });
  }

  applyFilters(): void {
    this.load(0);
  }

  clearFilters(): void {
    this.filters.reset({ search: '', type: '', categoryId: '', month: firstDayOfMonthISO().substring(0, 7) });
    this.load(0);
  }

  openCreate(): void {
    this.editing.set(null);
    this.suggestion.set(null);
    this.aiText.set('');
    this.form.reset({
      description: '',
      amount: 0,
      type: 'EXPENSE',
      date: todayISO(),
      accountId: this.accounts()[0]?.id ?? '',
      categoryId: '',
      status: 'CONFIRMED',
      notes: ''
    });
    this.modalOpen.set(true);
  }

  openEdit(transaction: Transaction): void {
    this.editing.set(transaction);
    this.suggestion.set(null);
    this.aiText.set('');
    this.form.reset({
      description: transaction.description,
      amount: transaction.amount,
      type: transaction.type,
      date: transaction.date.substring(0, 10),
      accountId: transaction.accountId,
      categoryId: transaction.categoryId ?? '',
      status: transaction.status,
      notes: transaction.notes ?? ''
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
      amount: Number(raw.amount),
      categoryId: raw.categoryId || null
    };
    const editing = this.editing();
    const request = editing
      ? this.api.updateTransaction(editing.id, payload)
      : this.api.createTransaction(payload);

    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(editing ? 'Transação atualizada.' : 'Transação registrada.');
        this.load(this.page());
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar a transação.');
      }
    });
  }

  remove(transaction: Transaction): void {
    if (!confirm(`Excluir a transação "${transaction.description}"?`)) {
      return;
    }
    this.api.deleteTransaction(transaction.id).subscribe({
      next: () => {
        this.toast.notify('Transação excluída.');
        this.load(this.page());
      },
      error: () => this.toast.error('Não foi possível excluir a transação.')
    });
  }

  classify(): void {
    const text = this.aiText().trim();
    if (!text) {
      return;
    }
    this.classifying.set(true);
    this.api.classify(text).subscribe({
      next: suggestion => {
        this.suggestion.set(suggestion);
        this.classifying.set(false);
      },
      error: () => {
        this.classifying.set(false);
        this.toast.error('Não foi possível analisar o texto.');
      }
    });
  }

  applySuggestion(): void {
    const suggestion = this.suggestion();
    if (!suggestion) return;
    this.form.patchValue({
      type: suggestion.type,
      description: suggestion.description,
      categoryId: suggestion.categoryId ?? '',
      amount: suggestion.amount ?? this.form.controls.amount.value
    });
    this.toast.notify('Sugestão aplicada. Revise antes de salvar.');
  }

  categoryOptions(): Category[] {
    const type = this.form.controls.type.value;
    return this.categories().filter(category => category.type === type && !category.archived);
  }

  changeType(): void {
    const selected = this.form.controls.categoryId.value;
    if (selected && !this.categoryOptions().some(category => category.id === selected)) {
      this.form.controls.categoryId.setValue('');
    }
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages()) return;
    this.load(page);
  }

  confidenceLabel(confidence: number): string {
    return `${Math.round(confidence * 100)}% de confiança`;
  }
}

function lastDay(month: string): string {
  const [year, monthNumber] = month.split('-').map(Number);
  return new Date(year, monthNumber, 0).toISOString().substring(0, 10);
}
