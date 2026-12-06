import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { ThemeService } from '../../core/theme.service';
import { ToastService } from '../../core/toast.service';
import { User } from '../../core/models';
import { initials } from '../../core/format';
import { IconComponent } from '../../shared/icon.component';

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent],
  templateUrl: './settings.component.html',
  styleUrl: './settings.component.scss'
})
export class SettingsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  private readonly toast = inject(ToastService);
  private readonly fb = inject(FormBuilder);

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly deleting = signal(false);
  readonly initials = initials;

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    currency: ['BRL', [Validators.required]],
    locale: ['pt-BR', [Validators.required]],
    theme: ['dark', [Validators.required]],
    emergencyFundMonths: [6, [Validators.required, Validators.min(1), Validators.max(24)]]
  });

  ngOnInit(): void {
    this.api.profile().subscribe({
      next: user => {
        this.patch(user);
        this.loading.set(false);
      },
      error: () => {
        const user = this.auth.user();
        if (user) this.patch(user);
        this.loading.set(false);
      }
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.api.updateProfile(this.form.getRawValue()).subscribe({
      next: user => {
        this.auth.updateUser(user);
        this.theme.theme.set(user.theme);
        this.saving.set(false);
        this.toast.notify('Perfil atualizado.');
      },
      error: response => {
        this.saving.set(false);
        this.toast.error(response.error?.message ?? 'Não foi possível atualizar o perfil.');
      }
    });
  }

  setTheme(theme: 'dark' | 'light'): void {
    this.theme.theme.set(theme);
    this.form.controls.theme.setValue(theme);
  }

  deleteAccount(): void {
    if (!confirm('Excluir sua conta e todos os dados financeiros? Esta ação não pode ser desfeita.')) {
      return;
    }
    if (!confirm('Tem certeza absoluta? Todos os registros serão removidos.')) {
      return;
    }
    this.deleting.set(true);
    this.api.deleteAccount().subscribe({
      next: () => {
        this.toast.notify('Conta excluída.');
        this.auth.logout();
      },
      error: () => {
        this.deleting.set(false);
        this.toast.error('Não foi possível excluir a conta.');
      }
    });
  }

  private patch(user: User): void {
    this.form.reset({
      name: user.name,
      email: user.email,
      currency: user.currency || 'BRL',
      locale: user.locale || 'pt-BR',
      theme: user.theme || 'dark',
      emergencyFundMonths: user.emergencyFundMonths ?? 6
    });
  }
}
