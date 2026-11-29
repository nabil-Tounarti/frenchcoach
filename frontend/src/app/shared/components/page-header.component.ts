import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-page-header',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div class="text">
        @if (eyebrow()) {
          <p class="eyebrow">{{ eyebrow() }}</p>
        }
        <h1>{{ title() }}</h1>
        @if (subtitle()) {
          <p class="subtitle">{{ subtitle() }}</p>
        }
      </div>
      <div class="actions">
        <ng-content />
      </div>
    </header>
  `,
  styles: [
    `
      .page-header {
        display: flex;
        align-items: flex-end;
        justify-content: space-between;
        gap: 24px;
        margin-bottom: 26px;
        flex-wrap: wrap;
      }
      .eyebrow {
        margin: 0 0 8px;
        font-size: 11px;
        font-weight: 700;
        letter-spacing: 0.14em;
        text-transform: uppercase;
        color: var(--rouge);
      }
      h1 {
        margin: 0;
        font-family: var(--font-display);
        font-size: clamp(28px, 3.4vw, 42px);
        font-weight: 600;
        letter-spacing: -0.025em;
        line-height: 1.08;
        color: var(--ink);
      }
      .subtitle {
        margin: 10px 0 0;
        color: var(--muted);
        max-width: 62ch;
        line-height: 1.55;
      }
      .actions {
        display: flex;
        align-items: center;
        gap: 10px;
      }
      @media (max-width: 640px) {
        .page-header {
          margin-bottom: 18px;
        }
      }
    `,
  ],
})
export class PageHeaderComponent {
  readonly eyebrow = input<string>('');
  readonly title = input.required<string>();
  readonly subtitle = input<string>('');
}
