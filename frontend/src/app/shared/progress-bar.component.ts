import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-progress-bar',
  standalone: true,
  template: `
    <div class="progress" [class.over]="value >= 100" [style.height.px]="height">
      <span [style.width.%]="clamped()" [style.background]="color"></span>
    </div>
  `
})
export class ProgressBarComponent {
  @Input() value = 0;
  @Input() color = 'var(--primary)';
  @Input() height = 8;

  clamped(): number {
    return Math.min(100, Math.max(0, Number(this.value) || 0));
  }
}
