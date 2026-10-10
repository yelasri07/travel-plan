import { AfterViewInit, Component, HostListener, inject, OnDestroy, output } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { DashboardService } from '../../../features/dashboard/services/dashboard.service';
import { ToastService } from '../../../core/services/toast.service';
import { Confirmable } from '../../decorators/confirm.decorator';

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-create-edit',
  styleUrl: './create-edit.component.css',
  templateUrl: './create-edit.component.html',
})
export class CreateEditComponent implements AfterViewInit, OnDestroy {
  private dashboardService = inject(DashboardService)
  private toast = inject(ToastService)

  closeCreateUserDialog = output()

  userForm = new FormGroup({
    username: new FormControl('', [Validators.required, Validators.minLength(3), Validators.maxLength(30)]),
    email: new FormControl('', [Validators.required, Validators.email]),
    password: new FormControl('', [Validators.required, Validators.minLength(8), Validators.maxLength(128)])
  })

  ngAfterViewInit(): void {
    document.body.style.overflow = 'hidden'
  }

  ngOnDestroy(): void {
    document.body.style.overflow = 'auto'
  }

  onSubmit() {
    if (!this.userForm.valid) {
      this.userForm.markAllAsTouched();
      return;
    }

    this.dashboardService.createUser(this.userForm.value).subscribe({
      next: () => {
        this.toast.show('success', 'User created successfully.')
        this.closeCreateUserDialog.emit()
      },
      error: (err) => {
        const errorPayload = err.error;

        if (errorPayload?.validationErrors) {
          Object.keys(errorPayload.validationErrors).forEach(field => {
            const control = this.userForm.get(field);
            if (control) {
              control.setErrors({ serverError: errorPayload.validationErrors[field] });
            }
          });
        } else {
          throw err;
        }
      }
    });
  }

  @Confirmable()
  closeCreateUserDialogWithConfirmation() {
    this.closeCreateUserDialog.emit();
  }

  @HostListener('click')
  onCloseCreateUserDialog() {
    const formValues = this.userForm.value;
    const hasUnsavedChanges = !!(formValues.username || formValues.email || formValues.password);

    if (!hasUnsavedChanges) {
      this.closeCreateUserDialog.emit();
    } else {
      this.closeCreateUserDialogWithConfirmation()
    }
  }

  get username() { return this.userForm.controls.username; }
  get email() { return this.userForm.controls.email; }
  get password() { return this.userForm.controls.password; }

}
