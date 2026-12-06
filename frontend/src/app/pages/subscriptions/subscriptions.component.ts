import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { Account, Category, Subscription } from '../../core/models';
import { formatBRL, formatDate } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-subscriptions',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, EmptyStateComponent],
  templateUrl: './subscriptions.component.html',
  styleUrl: './subscriptions.component.scss'
})
export class SubscriptionsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly subscriptions = signal<Subscription[]>([]);
  readonly categories = signal<Category[]>([]);
  readonly accounts = signal<Account[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly modalOpen = signal(false);
  readonly editing = signal<Subscription | null>(null);

  readonly formatBRL = formatBRL;
  readonly formatDate = formatDate;

  readonly active = computed(() => this.subscriptions().filter(s => s.status === 'ACTIVE'));
  readonly monthlyTotal = computed(() => this.active().reduce((sum, s) => sum + Number(s.monthlyCost), 0));
  readonly annualTotal = computed(() => this.active().reduce((sum, s) => sum + Number(s.annualCost), 0));

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    amount: [0, [Validators.required, Validators.min(0.01)]],
    frequency: ['MONTHLY', [Validators.required]],
    billingDay: [1, [Validators.required, Validators.min(1), Validators.max(31)]],
    categoryId: [''],
    accountId: [''],
    status: ['ACTIVE']
  });

  ngOnInit(): void {
    this.api.categories().subscribe(data => this.categories.set(data.filter(c => c.type === 'EXPENSE')));
    this.api.accounts().subscribe(data => this.accounts.set(data));
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.subscriptions().subscribe({
      next: data => {
        this.subscriptions.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as assinaturas.');
      }
    });
  }

  openCreate(): void {
    this.editing.set(null);
    this.form.reset({
      name: '', amount: 0, frequency: 'MONTHLY', billingDay: 1,
      categoryId: '', accountId: this.accounts()[0]?.id ?? '', status: 'ACTIVE'
    });
    this.modalOpen.set(true);
  }

  openEdit(subscription: Subscription): void {
    this.editing.set(subscription);
    this.form.reset({
      name: subscription.name,
      amount: subscription.amount,
      frequency: subscription.frequency,
      billingDay: subscription.billingDay,
      categoryId: subscription.categoryId ?? '',
      accountId: subscription.accountId ?? '',
      status: subscription.status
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
      billingDay: Number(raw.billingDay),
      categoryId: raw.categoryId || null,
      accountId: raw.accountId || null
    };
    const editing = this.editing();
    const request = editing
      ? this.api.updateSubscription(editing.id, payload)
      : this.api.createSubscription(payload);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(editing ? 'Assinatura atualizada.' : 'Assinatura criada.');
        this.load();
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar a assinatura.');
      }
    });
  }

  cancel(subscription: Subscription): void {
    if (!confirm(`Cancelar a assinatura "${subscription.name}"?`)) return;
    this.api.cancelSubscription(subscription.id).subscribe({
      next: () => {
        this.toast.notify('Assinatura cancelada.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível cancelar a assinatura.')
    });
  }

  remove(subscription: Subscription): void {
    if (!confirm(`Excluir a assinatura "${subscription.name}"?`)) return;
    this.api.deleteSubscription(subscription.id).subscribe({
      next: () => {
        this.toast.notify('Assinatura excluída.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível excluir a assinatura.')
    });
  }

  frequencyLabel(frequency: string): string {
    return frequency === 'WEEKLY' ? 'Semanal' : frequency === 'YEARLY' ? 'Anual' : 'Mensal';
  }
}
