import { Injectable, signal } from '@angular/core';

export interface Toast {
  id: number;
  message: string;
  type: 'success' | 'error' | 'info';
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly toasts = signal<Toast[]>([]);
  private sequence = 0;

  notify(message: string, type: Toast['type'] = 'success'): void {
    const id = ++this.sequence;
    this.toasts.update(items => [...items, { id, message, type }]);
    setTimeout(() => this.dismiss(id), 4200);
  }

  error(message: string): void {
    this.notify(message, 'error');
  }

  dismiss(id: number): void {
    this.toasts.update(items => items.filter(item => item.id !== id));
  }
}
