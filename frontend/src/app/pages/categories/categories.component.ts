import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { Category, FinancialType } from '../../core/models';
import { IconComponent } from '../../shared/icon.component';
import { ModalComponent } from '../../shared/modal.component';
import { EmptyStateComponent } from '../../shared/empty-state.component';

@Component({
  selector: 'app-categories',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent, ModalComponent, EmptyStateComponent],
  templateUrl: './categories.component.html',
  styleUrl: './categories.component.scss'
})
export class CategoriesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly toast = inject(ToastService);

  readonly categories = signal<Category[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly type = signal<FinancialType>('EXPENSE');
  readonly modalOpen = signal(false);
  readonly editing = signal<Category | null>(null);

  readonly filtered = computed(() =>
    this.categories().filter(category => category.type === this.type() && !category.archived)
  );
  readonly archived = computed(() =>
    this.categories().filter(category => category.type === this.type() && category.archived)
  );
  readonly counts = computed(() => ({
    EXPENSE: this.categories().filter(category => category.type === 'EXPENSE' && !category.archived).length,
    INCOME: this.categories().filter(category => category.type === 'INCOME' && !category.archived).length
  }));

  readonly icons = ['tag', 'utensils', 'car', 'home', 'heart', 'book', 'gamepad', 'shopping-bag',
    'repeat', 'briefcase', 'piggy-bank', 'landmark', 'wallet', 'circle-dollar', 'flag', 'umbrella'];
  readonly colors = ['#48d890', '#88d048', '#20b880', '#5cc8ff', '#c084fc', '#f0b429', '#ef5a5a',
    '#f97316', '#8ba39a'];

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(80)]],
    type: ['EXPENSE' as FinancialType, [Validators.required]],
    color: ['#48d890'],
    icon: ['tag'],
    essential: [false]
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.api.categories().subscribe({
      next: data => {
        this.categories.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as categorias.');
      }
    });
  }

  setType(type: FinancialType): void {
    this.type.set(type);
  }

  openCreate(): void {
    this.editing.set(null);
    this.form.reset({ name: '', type: this.type(), color: '#48d890', icon: 'tag', essential: false });
    this.modalOpen.set(true);
  }

  openEdit(category: Category): void {
    if (category.system) return;
    this.editing.set(category);
    this.form.reset({
      name: category.name,
      type: category.type,
      color: category.color || '#48d890',
      icon: category.icon || 'tag',
      essential: category.essential
    });
    this.modalOpen.set(true);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    const editing = this.editing();
    const request = editing
      ? this.api.updateCategory(editing.id, this.form.getRawValue())
      : this.api.createCategory(this.form.getRawValue());
    request.subscribe({
      next: () => {
        this.saving.set(false);
        this.modalOpen.set(false);
        this.toast.notify(editing ? 'Categoria atualizada.' : 'Categoria criada.');
        this.load();
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível salvar a categoria.');
      }
    });
  }

  toggleArchive(category: Category): void {
    if (category.system) return;
    this.api.archiveCategory(category.id, !category.archived).subscribe({
      next: () => {
        this.toast.notify(category.archived ? 'Categoria reativada.' : 'Categoria arquivada.');
        this.load();
      },
      error: () => this.toast.error('Não foi possível alterar a categoria.')
    });
  }
}
