import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { Asset, NetWorth } from '../../core/models';
import { formatBRL } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-networth',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, EmptyStateComponent],
  templateUrl: './networth.component.html',
  styleUrl: './networth.component.scss'
})
export class NetworthComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly data = signal<NetWorth | null>(null);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly modalOpen = signal(false);
  readonly kind = signal<'asset' | 'liability'>('asset');

  readonly formatBRL = formatBRL;

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    type: ['PROPERTY', [Validators.required]],
    value: [0, [Validators.required, Validators.min(0)]],
    notes: ['']
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.netWorth().subscribe({
      next: data => {
        this.data.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar o patrimônio.');
      }
    });
  }

  openCreate(kind: 'asset' | 'liability'): void {
    this.kind.set(kind);
    this.form.reset({
      name: '',
      type: kind === 'asset' ? 'PROPERTY' : 'LOAN',
      value: 0,
      notes: ''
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
    const payload = { ...raw, value: Number(raw.value) };
    const request = this.kind() === 'asset'
      ? this.api.createAsset(payload)
      : this.api.createLiability(payload);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(this.kind() === 'asset' ? 'Ativo adicionado.' : 'Passivo adicionado.');
        this.load();
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar.');
      }
    });
  }

  remove(item: Asset, kind: 'asset' | 'liability'): void {
    if (!confirm(`Excluir "${item.name}"?`)) return;
    const request = kind === 'asset' ? this.api.deleteAsset(item.id) : this.api.deleteLiability(item.id);
    request.subscribe({
      next: () => {
        this.toast.notify('Item removido.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível remover o item.')
    });
  }

  typeLabel(type: string): string {
    const labels: Record<string, string> = {
      PROPERTY: 'Imóvel', INVESTMENT: 'Investimento', VEHICLE: 'Veículo',
      LOAN: 'Empréstimo', FINANCING: 'Financiamento', OTHER: 'Outro'
    };
    return labels[type] ?? type;
  }
}
