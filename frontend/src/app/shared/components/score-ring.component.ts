import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';

@Component({
  selector: 'app-score-ring',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="ring" [class]="tone()" [style.width.px]="size()" [style.height.px]="size()">
      <svg [attr.width]="size()" [attr.height]="size()" [attr.viewBox]="'0 0 ' + size() + ' ' + size()">
        <circle
          class="track"
          [attr.cx]="size() / 2"
          [attr.cy]="size() / 2"
          [attr.r]="radius()"
          fill="none"
          [attr.stroke-width]="stroke()"
        />
        <circle
          class="value"
          [attr.cx]="size() / 2"
          [attr.cy]="size() / 2"
          [attr.r]="radius()"
          fill="none"
          [attr.stroke-width]="stroke()"
          stroke-linecap="round"
          [attr.stroke-dasharray]="circumference()"
          [attr.stroke-dashoffset]="dashOffset()"
          [attr.transform]="'rotate(-90 ' + size() / 2 + ' ' + size() / 2 + ')'"
        />
      </svg>
      <div class="content">
        <strong>{{ display() }}</strong>
        @if (label()) {
          <span>{{ label() }}</span>
        }
      </div>
    </div>
  `,
  styles: [
    `
      .ring {
        position: relative;
        display: inline-grid;
        place-items: center;
        flex: none;
        color: var(--bleu);
      }
      svg {
        position: absolute;
        inset: 0;
      }
      .track {
        stroke: var(--line);
      }
      .value {
        stroke: currentColor;
        transition: stroke-dashoffset 0.7s cubic-bezier(0.22, 1, 0.36, 1);
      }
      .content {
        display: flex;
        flex-direction: column;
        align-items: center;
        line-height: 1;
      }
      strong {
        font-family: var(--font-display);
        font-size: calc(var(--ring-size, 92px) * 0.28);
        font-weight: 600;
        color: var(--ink);
        letter-spacing: -0.02em;
      }
      span {
        margin-top: 3px;
        font-size: 9px;
        text-transform: uppercase;
        letter-spacing: 0.12em;
        color: var(--muted);
        font-weight: 600;
      }
      .rouge {
        color: var(--rouge);
      }
      .green {
        color: var(--green);
      }
      .gold {
        color: var(--gold);
      }
    `,
  ],
})
export class ScoreRingComponent {
  readonly value = input<number>(0);
  readonly size = input<number>(92);
  readonly stroke = input<number>(7);
  readonly label = input<string>('');
  readonly suffix = input<string>('%');
  readonly tone = input<'bleu' | 'rouge' | 'green' | 'gold'>('bleu');

  readonly radius = computed(() => (this.size() - this.stroke()) / 2);
  readonly circumference = computed(() => 2 * Math.PI * this.radius());
  readonly dashOffset = computed(() => {
    const clamped = Math.max(0, Math.min(100, this.value()));
    return this.circumference() * (1 - clamped / 100);
  });
  readonly display = computed(() => `${Math.round(this.value())}${this.suffix()}`);
}
