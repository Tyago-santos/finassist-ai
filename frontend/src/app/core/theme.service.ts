import { Injectable, effect, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  readonly theme = signal<'dark' | 'light'>(
    (localStorage.getItem('fa.theme') as 'dark' | 'light') || 'dark'
  );

  constructor() {
    effect(() => {
      const theme = this.theme();
      document.body.classList.toggle('light', theme === 'light');
      localStorage.setItem('fa.theme', theme);
    });
  }

  toggle(): void {
    this.theme.update(current => (current === 'dark' ? 'light' : 'dark'));
  }
}
