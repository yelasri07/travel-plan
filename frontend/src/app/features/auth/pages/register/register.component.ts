import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/services/auth.service';
import { ToastService } from '../../../../core/services/toast.service';

export type RoleName = 'TRAVELER' | 'TRAVEL_MANAGER'

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrl: './register.component.css',
})
export class RegisterComponent {
  private authService = inject(AuthService);
  private router = inject(Router);
  private toast = inject(ToastService);

  isLoading = signal(false);
  errorMessage = signal('');

  registerForm = new FormGroup({
    username: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(3), Validators.maxLength(30)],
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(255)],
    }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(6), Validators.maxLength(300)],
    }),
    role: new FormControl<RoleName>('TRAVELER', {
      nonNullable: true,
      validators: [Validators.required],
    }),
    // the box is empty at the start, the user must check it
    consent: new FormControl(false, {
      nonNullable: true,
      validators: [Validators.requiredTrue],
    }),
  });

  handleOnSubmit() {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set('');

    // the backend does not need the consent field
    const { username, email, password, role } = this.registerForm.getRawValue();

    this.authService.register({ username, email, password, role }).subscribe({
      next: (response) => {
        this.isLoading.set(false);
        this.authService.setCurrentUser(response);
        localStorage.setItem('token', response.token!);
        this.toast.show('success', 'Account created successfully.');
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.isLoading.set(false);
        const backendError = err.error;

        if (backendError?.validationErrors) {
          Object.entries(backendError.validationErrors).forEach(([field, message]) => {
            const control = this.registerForm.get(field);
            if (control) {
              control.setErrors({ serverError: message as string });
              control.markAsTouched();
            }
          });
        } else if (backendError?.message) {
          this.errorMessage.set(backendError.message);
        } else {
          this.errorMessage.set('An unexpected error occurred. Please try again.');
        }
      },
    });
  }

  get username() {
    return this.registerForm.controls.username;
  }

  get email() {
    return this.registerForm.controls.email;
  }

  get password() {
    return this.registerForm.controls.password;
  }

  get consent() {
    return this.registerForm.controls.consent;
  }

  get role() {
    return this.registerForm.controls.role;
  }
}