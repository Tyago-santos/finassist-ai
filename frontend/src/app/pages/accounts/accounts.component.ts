import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { apiErrorMessage } from '../../core/http-errors';
import { Account } from '../../core/models';
import { formatBRL } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-accounts',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, EmptyStateComponent],
  templateUrl: './accounts.component.html',
  styleUrl: './accounts.component.scss'
})
export class AccountsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly accounts = signal<Account[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly modalOpen = signal(false);
  readonly editing = signal<Account | null>(null);
  readonly formatBRL = formatBRL;

  readonly totalBalance = computed(() =>
    this.accounts().filter(account => !account.archived)
      .reduce((total, account) => total + Number(account.currentBalance), 0)
  );

  readonly typeLabels: Record<string, string> = {
    CHECKING: 'Conta corrente',
    SAVINGS: 'Poupança',
    CASH: 'Dinheiro',
    DIGITAL_WALLET: 'Carteira digital',
    OTHER: 'Outra'
  };

  readonly typeIcons: Record<string, string> = {
    CHECKING: 'wallet',
    SAVINGS: 'piggy-bank',
    CASH: 'circle-dollar',
    DIGITAL_WALLET: 'wallet',
    OTHER: 'landmark'
  };

  readonly colors = ['#48d890', '#88d048', '#20b880', '#5cc8ff', '#c084fc', '#f0b429', '#ef5a5a'];

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    type: ['CHECKING', [Validators.required]],
    initialBalance: [0, [Validators.required]],
    color: ['#48d890'],
    icon: ['']
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.accounts().subscribe({
      next: data => {
        this.accounts.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as contas.');
      }
    });
  }

  openCreate(): void {
    this.editing.set(null);
    this.form.reset({ name: '', type: 'CHECKING', initialBalance: 0, color: '#48d890', icon: '' });
    this.modalOpen.set(true);
  }

  openEdit(account: Account): void {
    this.editing.set(account);
    this.form.reset({
      name: account.name,
      type: account.type,
      initialBalance: account.initialBalance,
      color: account.color || '#48d890',
      icon: account.icon ?? ''
    });
    this.modalOpen.set(true);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const payload = { ...this.form.getRawValue(), initialBalance: Number(this.form.controls.initialBalance.value) };
    const editing = this.editing();
    const request = editing ? this.api.updateAccount(editing.id, payload) : this.api.createAccount(payload);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(editing ? 'Conta atualizada.' : 'Conta criada.');
        this.load();
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(apiErrorMessage(response, 'Não foi possível salvar a conta.'));
      }
    });
  }

  toggleArchive(account: Account): void {
    this.api.archiveAccount(account.id, !account.archived).subscribe({
      next: () => {
        this.toast.notify(account.archived ? 'Conta reativada.' : 'Conta arquivada.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível alterar a conta.')
    });
  }
}
