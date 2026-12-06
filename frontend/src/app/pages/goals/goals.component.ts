import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { Goal } from '../../core/models';
import { formatBRL, formatDate, percent } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { ProgressBarComponent } from '../../shared/progress-bar.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-goals',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, ProgressBarComponent, EmptyStateComponent],
  templateUrl: './goals.component.html',
  styleUrl: './goals.component.scss'
})
export class GoalsComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly goals = signal<Goal[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly modalOpen = signal(false);
  readonly editing = signal<Goal | null>(null);
  readonly contributionGoal = signal<Goal | null>(null);
  readonly contributionOpen = signal(false);
  readonly contributing = signal(false);

  readonly formatBRL = formatBRL;
  readonly formatDate = formatDate;
  readonly percent = percent;

  readonly totalTarget = computed(() => this.goals().reduce((sum, goal) => sum + Number(goal.targetAmount), 0));
  readonly totalSaved = computed(() => this.goals().reduce((sum, goal) => sum + Number(goal.savedAmount), 0));

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    description: [''],
    targetAmount: [0, [Validators.required, Validators.min(0.01)]],
    savedAmount: [0, [Validators.min(0)]],
    deadline: ['']
  });

  readonly contributionForm = this.fb.nonNullable.group({
    amount: [0, [Validators.required, Validators.min(0.01)]]
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.goals().subscribe({
      next: data => {
        this.goals.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as metas.');
      }
    });
  }

  openCreate(): void {
    this.editing.set(null);
    this.form.reset({ name: '', description: '', targetAmount: 0, savedAmount: 0, deadline: '' });
    this.modalOpen.set(true);
  }

  openEdit(goal: Goal): void {
    this.editing.set(goal);
    this.form.reset({
      name: goal.name,
      description: goal.description ?? '',
      targetAmount: goal.targetAmount,
      savedAmount: goal.savedAmount,
      deadline: goal.deadline ?? ''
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
      targetAmount: Number(raw.targetAmount),
      savedAmount: Number(raw.savedAmount),
      deadline: raw.deadline || null
    };
    const editing = this.editing();
    const request = editing ? this.api.updateGoal(editing.id, payload) : this.api.createGoal(payload);
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(editing ? 'Meta atualizada.' : 'Meta criada.');
        this.load();
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar a meta.');
      }
    });
  }

  openContribution(goal: Goal): void {
    this.contributionGoal.set(goal);
    this.contributionForm.reset({ amount: 0 });
    this.contributionOpen.set(true);
  }

  contribute(): void {
    const goal = this.contributionGoal();
    if (!goal || this.contributionForm.invalid) {
      this.contributionForm.markAllAsTouched();
      return;
    }
    this.contributing.set(true);
    this.api.contributeGoal(goal.id, Number(this.contributionForm.controls.amount.value)).subscribe({
      next: () => {
        this.contributing.set(false);
        this.contributionOpen.set(false);
        this.toast.notify('Valor adicionado à meta.');
        this.load();
      },
      error: response => {
        this.contributing.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível adicionar o valor.');
      }
    });
  }

  remove(goal: Goal): void {
    if (!confirm(`Excluir a meta "${goal.name}"?`)) return;
    this.api.deleteGoal(goal.id).subscribe({
      next: () => {
        this.toast.notify('Meta excluída.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível excluir a meta.')
    });
  }

  goalIcon(goal: Goal): string {
    const name = goal.name.toLowerCase();
    if (name.includes('viagem')) return '🏖️';
    if (name.includes('carro') || name.includes('moto')) return '🚗';
    if (name.includes('casa') || name.includes('apart')) return '🏡';
    if (name.includes('reserva') || name.includes('emerg')) return '🛟';
    if (name.includes('estudo') || name.includes('curso')) return '🎓';
    return '🎯';
  }

  daysLeft(goal: Goal): string {
    if (!goal.deadline) return 'Sem prazo definido';
    const diff = Math.ceil((new Date(goal.deadline + 'T12:00:00').getTime() - Date.now()) / 86400000);
    if (diff < 0) return 'Prazo encerrado';
    if (diff === 0) return 'Termina hoje';
    return `${diff} dia(s) restante(s)`;
  }
}
