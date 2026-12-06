import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { AuthService } from '../core/auth.service';
import { ThemeService } from '../core/theme.service';
import { ToastService } from '../core/toast.service';
import { IconComponent } from '../shared/icon.component';
import { initials } from '../core/format';

interface NavItem {
  label: string;
  path: string;
  icon: string;
  section?: string;
}

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, ReactiveFormsModule, IconComponent],
  templateUrl: './shell.component.html',
  styleUrl: './shell.component.scss'
})
export class ShellComponent {
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  readonly toast = inject(ToastService);
  private readonly router = inject(Router);

  readonly menuOpen = signal(false);
  readonly searchControl = new FormControl('', { nonNullable: true });
  readonly initials = initials;

  readonly nav: NavItem[] = [
    { label: 'Dashboard', path: '/dashboard', icon: 'home' },
    { label: 'Transações', path: '/transactions', icon: 'list' },
    { label: 'Contas', path: '/accounts', icon: 'wallet' },
    { label: 'Categorias', path: '/categories', icon: 'tags' },
    { label: 'Orçamentos', path: '/budgets', icon: 'target' },
    { label: 'Metas', path: '/goals', icon: 'flag' },
    { label: 'Assinaturas', path: '/subscriptions', icon: 'repeat' },
    { label: 'Dívidas', path: '/debts', icon: 'credit-card' },
    { label: 'Planejamento', path: '/planning', icon: 'calendar' },
    { label: 'Patrimônio', path: '/net-worth', icon: 'landmark' },
    { label: 'Relatórios', path: '/reports', icon: 'bar-chart' },
    { label: 'Assistente IA', path: '/assistant', icon: 'bot' },
    { label: 'Configurações', path: '/settings', icon: 'settings' }
  ];

  search(event: Event): void {
    event.preventDefault();
    const term = this.searchControl.value.trim();
    this.searchControl.setValue('');
    this.menuOpen.set(false);
    this.router.navigate(['/transactions'], { queryParams: term ? { search: term } : {} });
  }

  logout(): void {
    this.auth.logout();
  }
}
