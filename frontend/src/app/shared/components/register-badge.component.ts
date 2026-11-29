import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { RegisterCode } from '../../core/models/models';

@Component({
  selector: 'app-register-badge',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="badge" [class]="code().toLowerCase()">{{ label() }}</span>`,
  styles: [
    `
      .badge {
        display: inline-flex;
        align-items: center;
        padding: 3px 9px;
        border-radius: 999px;
        font-size: 10.5px;
        font-weight: 700;
        letter-spacing: 0.09em;
        text-transform: uppercase;
        border: 1px solid transparent;
      }
      .argot {
        background: var(--rouge-soft);
        color: #9b2f28;
        border-color: #f1cdc8;
      }
      .neutre {
        background: var(--bleu-soft);
        color: #23408f;
        border-color: #d3dcf5;
      }
      .soutenu {
        background: #f6efdd;
        color: #8a6414;
        border-color: #eadcb8;
      }
    `,
  ],
})
export class RegisterBadgeComponent {
  readonly code = input.required<RegisterCode | string>();
  readonly label = computed(() => {
    const labels: Record<string, string> = { ARGOT: 'Argot', NEUTRE: 'Neutre', SOUTENU: 'Soutenu' };
    return labels[this.code().toUpperCase()] ?? this.code();
  });
}
