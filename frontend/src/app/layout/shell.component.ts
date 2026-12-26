import { Component, ElementRef, HostListener, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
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
  featured?: boolean;
}

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent],
  templateUrl: './shell.component.html',
  styleUrl: './shell.component.scss'
})
export class ShellComponent {
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  readonly toast = inject(ToastService);
  private readonly host = inject(ElementRef);
  private readonly router = inject(Router);

  readonly menuOpen = signal(false);
  readonly profileOpen = signal(false);
  readonly assistantLayout = signal(this.router.url.startsWith('/assistant'));
  readonly initials = initials;

  constructor() {
    this.router.events
      .pipe(
        filter((event): event is NavigationEnd => event instanceof NavigationEnd),
        takeUntilDestroyed()
      )
      .subscribe(event => this.assistantLayout.set(event.urlAfterRedirects.startsWith('/assistant')));
  }

  readonly nav: NavItem[] = [
    { label: 'Agente Fin', path: '/assistant', icon: 'sparkles', featured: true },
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
    { label: 'Configurações', path: '/settings', icon: 'settings' }
  ];

  @HostListener('document:click', ['$event'])
  closeProfileOnOutsideClick(event: MouseEvent): void {
    if (!this.profileOpen()) {
      return;
    }
    const target = event.target as Node | null;
    const menu = this.host.nativeElement.querySelector('.profile-menu') as HTMLElement | null;
    if (target && menu && !menu.contains(target)) {
      this.profileOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  closeProfileOnEscape(): void {
    this.profileOpen.set(false);
  }

  logout(): void {
    this.profileOpen.set(false);
    this.auth.logout();
  }
}
