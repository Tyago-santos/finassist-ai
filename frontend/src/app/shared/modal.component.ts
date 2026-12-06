import { Component, EventEmitter, Input, Output } from '@angular/core';
import { IconComponent } from './icon.component';

@Component({
  selector: 'app-modal',
  standalone: true,
  imports: [IconComponent],
  template: `
    <div class="modal-backdrop" (click)="close.emit()">
      <div class="modal-panel" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <header class="modal-head">
          <div>
            <h2>{{ title }}</h2>
            @if (subtitle) { <p>{{ subtitle }}</p> }
          </div>
          <button type="button" class="icon-btn" (click)="close.emit()" aria-label="Fechar">
            <app-icon name="x" [size]="18"/>
          </button>
        </header>
        <div class="modal-body">
          <ng-content/>
        </div>
      </div>
    </div>
  `
})
export class ModalComponent {
  @Input({ required: true }) title = '';
  @Input() subtitle = '';
  @Output() close = new EventEmitter<void>();
}
