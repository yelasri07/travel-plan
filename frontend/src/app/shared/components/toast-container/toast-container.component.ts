import { Component, inject } from '@angular/core';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  imports: [],
  selector: 'app-toast-container',
  styleUrl: './toast-container.component.css',
  templateUrl: './toast-container.component.html',
})
export class ToastContainerComponent {
  readonly toastService = inject(ToastService);

  icon(type: string): string {
    return ({ success: '✓', error: '!', warning: '!', info: 'i' } as Record<string, string>)[type] ?? 'i';
  }
}
