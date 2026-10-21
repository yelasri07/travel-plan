import { Component, inject, OnInit, signal } from '@angular/core';
import { PaymentService } from '../../../../core/services/payment.service';
import { PaymentMethods } from '../../../../core/interfaces/payment.interface';
import { CommonModule } from '@angular/common';
import { ToastService } from '../../../../core/services/toast.service';
import { Confirmable } from '../../../../shared/decorators/confirm.decorator';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';

export type PaymentProvider = 'PAYPAL' | 'STRIPE';

@Component({
  imports: [CommonModule, ReactiveFormsModule],
  selector: 'app-payments',
  styleUrl: './payments.component.css',
  templateUrl: './payments.component.html',
})
export class PaymentsComponent implements OnInit {
  private paymentService = inject(PaymentService)
  private toast = inject(ToastService)

  providers = signal<PaymentMethods[] | null>(null)
  editingId = signal<string | null>(null);
  editingDescription = signal<string>('');
  showCreateForm = signal<boolean>(false);
  isSubmitting = signal<boolean>(false);

  availableProviders: PaymentProvider[] = ['PAYPAL', 'STRIPE'];

  createForm = new FormGroup({
    provider: new FormControl('', [Validators.required]),
    description: new FormControl('', [Validators.maxLength(500)])
  })

  ngOnInit(): void {
    this.paymentService.getPaymentMethods().subscribe(res => {
      this.providers.set(res)
    })
  }

  toggleCreateForm(): void {
    this.showCreateForm.update((val) => !val);
    if (!this.showCreateForm()) {
      this.createForm.reset();
    }
  }

  startEditing(item: PaymentMethods): void {
    this.editingId.set(item.id);
    this.editingDescription.set(item.description || '');
  }

  onInputDescription(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.editingDescription.set(input.value);
  }

  cancelEditing(): void {
    this.editingId.set(null);
    this.editingDescription.set('');
  }

  onCreateSubmit(): void {
    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    const payload = {
      provider: this.createForm.value.provider as PaymentProvider,
      description: this.createForm.value.description?.trim() || null,
    };

    this.paymentService.createPaymentMethod(payload).subscribe({
      next: (res) => {
        this.providers.update((list) => (list ? [res, ...list] : [res]));
        this.createForm.reset();
        this.showCreateForm.set(false);
        this.isSubmitting.set(false);
        this.toast.show('success', 'Provider added successfully.')
      },
      error: (err) => {
        this.isSubmitting.set(false);
        throw err
      },
    });
  }

  saveDescription(item: PaymentMethods): void {
    const updatedText = this.editingDescription().trim();

    if (updatedText === (item.description || '')) {
      this.cancelEditing();
      return;
    }

    this.paymentService.updatePaymentMethod(item.id, { description: updatedText }).subscribe({
      next: () => {
        this.toast.show('success', 'Provider description updated successfully.')
        this.providers.update((list) =>
          list
            ? list.map((p) => (p.id === item.id ? { ...p, description: updatedText } : p))
            : null
        );
        this.cancelEditing();
      },
      error: (err) => {
        this.cancelEditing();
        throw err
      },
    });
  }

  @Confirmable()
  deleteProvider(id: string): void {
    this.paymentService.deletePaymentMethod(id).subscribe(() => {
      this.toast.show('success', 'Provider deleted successfully.')
      this.providers.update((list) => (list ? list.filter((p) => p.id !== id) : null));
      if (this.editingId() === id) {
        this.cancelEditing();
      }
    });
  }

}
