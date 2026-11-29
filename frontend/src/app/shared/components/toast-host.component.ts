import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { ToastService } from '../../core/services/toast.service';
import { IconComponent } from './icon.component';

@Component({
  selector: 'app-toast-host',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [IconComponent],
  template: `
    <div class="toasts" role="status" aria-live="polite">
      @for (toast of toastService.toasts(); track toast.id) {
        <div class="toast" [class]="toast.kind">
          <app-icon [name]="toast.kind === 'success' ? 'check' : toast.kind === 'error' ? 'close' : 'spark'" [size]="16" />
          <p>{{ toast.message }}</p>
          <button type="button" (click)="toastService.dismiss(toast.id)" aria-label="Fermer">
            <app-icon name="close" [size]="14" />
          </button>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .toasts {
        position: fixed;
        right: 22px;
        bottom: 22px;
        z-index: 100;
        display: flex;
        flex-direction: column;
        gap: 10px;
        max-width: min(380px, calc(100vw - 32px));
      }
      .toast {
        display: flex;
        align-items: flex-start;
        gap: 10px;
        padding: 13px 14px;
        border-radius: 14px;
        background: var(--ink);
        color: #fff;
        box-shadow: 0 18px 40px -18px rgba(0, 0, 0, 0.55);
        animation: toast-in 0.28s cubic-bezier(0.22, 1, 0.36, 1);
      }
      .toast.success app-icon {
        color: #8fe0b8;
      }
      .toast.error {
        background: #7c2620;
      }
      .toast.info app-icon {
        color: #f0cd82;
      }
      p {
        flex: 1;
        margin: 0;
        font-size: 13.5px;
        line-height: 1.45;
      }
      button {
        flex: none;
        background: transparent;
        border: 0;
        color: inherit;
        opacity: 0.65;
        cursor: pointer;
        padding: 2px;
      }
      button:hover {
        opacity: 1;
      }
      @keyframes toast-in {
        from {
          opacity: 0;
          transform: translateY(10px) scale(0.98);
        }
      }
      @media (max-width: 640px) {
        .toasts {
          right: 16px;
          left: 16px;
          bottom: 16px;
          max-width: none;
        }
      }
    `,
  ],
})
export class ToastHostComponent {
  protected readonly toastService = inject(ToastService);
}
