import { Component, inject, input, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { ReportService } from '../../../core/services/report.service';
import { ToastService } from '../../../core/services/toast.service';
import { ReportTargetType } from '../../../core/interfaces/report.interface';

@Component({
  selector: 'app-report-button',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './report-button.component.html',
})
export class ReportButtonComponent {
  private reportService = inject(ReportService);
  private toast = inject(ToastService);

  targetType = input.required<ReportTargetType>();
  targetId = input.required<string>();
  label = input('Report');

  isOpen = signal(false);
  isSubmitting = signal(false);
  reason = new FormControl('', [Validators.required, Validators.maxLength(1000)]);

  open(event?: Event) {
    event?.stopPropagation();
    this.isOpen.set(true);
  }

  close() {
    this.isOpen.set(false);
    this.reason.reset();
  }

  submit() {
    if (this.reason.invalid) {
      this.reason.markAsTouched();
      return;
    }
    if (this.isSubmitting()) return;

    this.isSubmitting.set(true);
    this.reportService.createReport({
      target_type: this.targetType(),
      target_id: this.targetId(),
      reason: this.reason.value!.trim()
    })
      .pipe(finalize(() => this.isSubmitting.set(false)))
      .subscribe({
        next: () => {
          this.toast.show('success', 'Report submitted successfully.');
          this.close();
        },
        error: err => {
          this.toast.show('error', err.error?.message || 'Failed to submit report.');
        }
      });
  }
}
