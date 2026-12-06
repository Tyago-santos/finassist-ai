import { Component, Input } from '@angular/core';
import { IconComponent } from './icon.component';

@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [IconComponent],
  template: `
    <div class="empty-state">
      <span class="empty-icon"><app-icon [name]="icon" [size]="26"/></span>
      <strong>{{ title }}</strong>
      <p>{{ description }}</p>
      <ng-content/>
    </div>
  `
})
export class EmptyStateComponent {
  @Input() icon = 'info';
  @Input({ required: true }) title = '';
  @Input() description = '';
}
