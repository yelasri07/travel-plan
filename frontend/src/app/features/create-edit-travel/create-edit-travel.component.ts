import { Component, HostListener, inject, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormGroup, FormArray, FormControl, Validators, ReactiveFormsModule, AbstractControl, ValidationErrors } from '@angular/forms';
import { ToastService } from '../../core/services/toast.service';
import { MediaService } from '../../core/services/media.service';
import { TravelService } from '../../core/services/travel.service';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize } from 'rxjs';
import { Activity, Destination, Travel } from '../../core/interfaces/travel.interface';
import { NotFoundComponent } from '../../shared/components/not-found/not-found.component';
import { AuthService } from '../../core/services/auth.service';
import { COUNTRIES } from '../../core/constants/countries';

@Component({
  selector: 'app-create-edit-travel',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, NotFoundComponent],
  templateUrl: './create-edit-travel.component.html',
  styleUrl: './create-edit-travel.component.css',
})
export class CreateEditTravelComponent implements OnInit {
  private toast = inject(ToastService)
  private mediaService = inject(MediaService)
  private travelService = inject(TravelService)
  private router = inject(Router)
  private route = inject(ActivatedRoute)
  private authService = inject(AuthService)

  isSubmitting = signal<boolean>(false);
  selectedImages = signal<{ url: string; file: File }[]>([]);
  updatedTravelId = signal<string | null>(null);
  travelNotFound = signal<string | null>(null)
  countries = COUNTRIES

  maxImages = 6;
  maxFileSize = 2 * 1024 * 1024; // 2MB in bytes
  allowedMimeTypes = ['image/jpeg', 'image/png', 'image/webp'];

  travelForm = new FormGroup({
    title: new FormControl('', [Validators.required, Validators.maxLength(150)]),
    description: new FormControl('', [Validators.required, Validators.maxLength(2000)]),
    start_date: new FormControl('', [Validators.required, this.futureDateValidator]),
    end_date: new FormControl('', [Validators.required, this.futureDateValidator]),
    price: new FormControl('', [Validators.required]),
    transportation_details: new FormControl('', [Validators.maxLength(1000)]),
    destinations: new FormArray([], [Validators.required, Validators.maxLength(10)]),
    activities: new FormArray([], [Validators.maxLength(30)]),
    media_ids: new FormControl([])
  }, { validators: this.dateRangeValidator });

  ngOnInit(): void {

    const id = this.route.snapshot.paramMap.get('id');
    if (!id) {
      this.addDestination()
      return;
    };

    this.updatedTravelId.set(id);
    this.fetchTravel();
  }

  fetchTravel(): void {

    const id = this.updatedTravelId();
    if (!id) return;
    this.isSubmitting.set(true);

    this.travelService
      .getTravel(id)
      .pipe(
        finalize(() => this.isSubmitting.set(false))
      )
      .subscribe({
        next: (travel: Travel) => {
          if (travel.user_id != this.authService.currentUser()?.id && this.authService.currentUser()?.role != 'ADMIN') {
            this.toast.show('error', 'Access deniend');
            this.router.navigateByUrl('/')
            return;
          }

          this.travelForm.patchValue({
            title: travel.title,
            description: travel.description,
            price: travel.price,
            start_date: this.formatDateTimeLocal(travel.start_date),
            end_date: this.formatDateTimeLocal(travel.end_date),
            transportation_details:
              travel.transportation_details ?? ''
          });

          this.populateDestinations(travel.destinations ?? []);
          this.populateActivities(travel.activities ?? []);

          this.selectedImages.set(
            (travel.media_url ?? []).map(url => ({
              url,
              file: null as unknown as File
            }))
          );
        },
        error: err => {
          if (err.status == 404) {
            this.travelNotFound.set(err.error.message)
          }
          throw err
        }
      });
  }

  private populateDestinations(
    destinations: Destination[]
  ): void {
    const formArray = this.destinations;
    formArray.clear();

    if (destinations.length === 0) {
      return;
    }

    destinations.forEach(destination => {
      const group = this.createDestinationGroup();

      group.patchValue({
        location: destination.location,
        country: destination.country ?? '',
        description: destination.description ?? '',
        accommodation: destination.accommodation ?? ''
      });

      formArray.push(group);
    });
  }

  private populateActivities(
    activities: Activity[]
  ): void {
    const formArray = this.activities;
    formArray.clear();

    activities.forEach(activity => {
      const group = this.createActivityGroup();

      group.patchValue({
        title: activity.title,
        description: activity.description ?? ''
      });

      formArray.push(group);
    });
  }

  get destinations(): FormArray {
    return this.travelForm.get('destinations') as FormArray;
  }

  get activities(): FormArray {
    return this.travelForm.get('activities') as FormArray;
  }

  createDestinationGroup(): FormGroup {
    return new FormGroup({
      location: new FormControl('', [Validators.required, Validators.maxLength(50)]),
      country: new FormControl('', [Validators.required]),
      description: new FormControl('', [Validators.maxLength(2000)]),
      accommodation: new FormControl('', [Validators.maxLength(30)])
    });
  }

  addDestination(): void {
    if (this.destinations.length < 10) {
      this.destinations.push(this.createDestinationGroup());
    }
  }

  removeDestination(index: number): void {
    if (this.destinations.length > 1) {
      this.destinations.removeAt(index);
    }
  }

  createActivityGroup(): FormGroup {
    return new FormGroup({
      title: new FormControl('', [Validators.required, Validators.maxLength(150)]),
      description: new FormControl('', [Validators.maxLength(2000)])
    });
  }

  addActivity(): void {
    if (this.activities.length < 30) {
      this.activities.push(this.createActivityGroup());
    }
  }

  removeActivity(index: number): void {
    this.activities.removeAt(index);
  }

  onSubmit(): void {
    if (this.travelForm.invalid) {
      this.travelForm.markAllAsTouched();
      this.toast.show('error', 'Please fill in all fields correctly.');
      return;
    }

    this.isSubmitting.set(true);

    const formValue = this.travelForm.getRawValue();

    const files = this.selectedImages().filter(img => img.file).map(img => img.file);

    const travelPayload: any = {
      ...formValue,
      start_date: formValue.start_date ? new Date(formValue.start_date).toISOString() : null,
      end_date: formValue.end_date ? new Date(formValue.end_date).toISOString() : null,
      media_ids: this.selectedImages().filter(img => !img.file).map(img => img.url)
    };

    if (files.length > 0) {
      const formData = new FormData();
      files.forEach(file => {
        formData.append('media_files', file);
      });

      this.mediaService.submitMedia(formData).subscribe({
        next: (mediaResponse) => {
          travelPayload.media_ids = [...travelPayload.media_ids, ...mediaResponse.map(media => media.id)]
          this.submitToTravelService(travelPayload);
        },
        error: (err) => {
          this.isSubmitting.set(false);
          throw err
        }
      });
    } else {
      this.submitToTravelService(travelPayload);
    }
  }

  private submitToTravelService(payload: any): void {
    (!this.updatedTravelId() ? this.travelService.submitTravel(payload) : this.travelService.updateTravel(payload, this.updatedTravelId()!)).subscribe({
      next: (res) => {
        const message = !this.updatedTravelId() ? 'Travel plan created successfully!' : 'Travel plan updated successfully!'
        this.toast.show('success', message);
        this.router.navigate(['/travel', res.id])
        this.isSubmitting.set(false);
      },
      error: (err) => {
        this.isSubmitting.set(false);

        const validationErrors: Record<string, string> | undefined =
          err.error?.validationErrors;

        if (validationErrors) {
          this.applyServerValidationErrors(validationErrors);
          this.toast.show('error', 'Please fix the highlighted form errors.');
          return;
        }

        throw err
      }
    });
  }

  private applyServerValidationErrors(errors: Record<string, string>): void {
    Object.entries(errors).forEach(([fieldPath, message]) => {
      const normalizedPath = fieldPath.replace(/\[(\d+)\]/g, '.$1');
      const control = this.travelForm.get(normalizedPath);

      if (control) {
        control.setErrors({
          ...control.errors,
          serverError: message,
        });
        control.markAsTouched();
      } else if (fieldPath === 'dateRangeInvalid' || fieldPath === 'end_date_after_start_date') {
        this.travelForm.setErrors({
          ...this.travelForm.errors,
          serverError: message,
        });
      }
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;

    if (input.files) {
      const files = Array.from(input.files);
      let currentImageCount = this.selectedImages().length;

      if (currentImageCount + files.length > this.maxImages) {
        this.toast.show('error', `You can only upload a maximum of ${this.maxImages} files.`)
      }

      for (const file of files) {
        if (currentImageCount >= this.maxImages) break;

        if (file.size > this.maxFileSize) {

          this.toast.show('error', `File '${file.name}' exceeds the 2MB limit.`)
          continue;
        }

        if (!this.allowedMimeTypes.includes(file.type)) {
          this.toast.show('error', `File '${file.name}' is an invalid type. Only JPEG, PNG, and WEBP are allowed.`)
          continue;
        }

        const reader = new FileReader();
        reader.onload = (e: any) => {
          this.selectedImages.update(p => [...p, {
            url: e.target.result,
            file: file
          }]);
        };
        reader.readAsDataURL(file);

        currentImageCount++;
      }
    }

    input.value = '';
  }

  removeImage(index: number): void {
    this.selectedImages().splice(index, 1);
  }

  futureDateValidator(control: AbstractControl): ValidationErrors | null {
    if (!control.value) return null;
    const date = new Date(control.value);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return date >= today ? null : { pastDate: true };
  }

  dateRangeValidator(group: AbstractControl): ValidationErrors | null {
    const start = group.get('start_date')?.value;
    const end = group.get('end_date')?.value;
    if (start && end) {
      const startDate = new Date(start);
      const endDate = new Date(end);
      if (startDate > endDate) {
        return { dateRangeInvalid: true };
      }
    }
    return null;
  }

  getCurrentDateTime(): string {
    const now = new Date();
    now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
    return now.toISOString().slice(0, 16);
  }

  getMinEndDate(): string {
    const startDate = this.travelForm.get('start_date')?.value;
    if (startDate) {
      return startDate;
    }
    return this.getCurrentDateTime();
  }

  private formatDateTimeLocal(date: string | Date | null): string {
    if (!date) return '';

    const value = new Date(date);
    if (Number.isNaN(value.getTime())) return '';
    const pad = (n: number) => String(n).padStart(2, '0');
    return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}T${pad(value.getHours())}:${pad(value.getMinutes())}`;
  }

  @HostListener('window:beforeunload', ['$event'])
  unloadNotification(event: BeforeUnloadEvent): void {
    if (this.hasUnsavedChanges()) {
      event.preventDefault()
    }
  }

  hasUnsavedChanges(): boolean {
    return this.travelForm.dirty || this.selectedImages().length > 0;
  }
}
