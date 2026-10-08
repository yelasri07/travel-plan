import { Service, signal } from '@angular/core';

export type ToastType = 'success' | 'error' | 'warning' | 'info';

export interface Toast {
    id: number;
    type: ToastType;
    message: string;
}

@Service()
export class ToastService {
    private nextId = 0;
    private readonly toastState = signal<Toast[]>([]);
    readonly toasts = this.toastState.asReadonly();

    show(type: ToastType, message: string): void {
        const id = ++this.nextId;
        this.toastState.update((toasts) => [...toasts, { id, type, message }]);
        window.setTimeout(() => this.dismiss(id), 3500);
    }

    dismiss(id: number): void {
        this.toastState.update((toasts) => toasts.filter((toast) => toast.id !== id));
    }
}
