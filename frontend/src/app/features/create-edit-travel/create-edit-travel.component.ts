import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormGroup, FormArray, FormControl, Validators, ReactiveFormsModule, AbstractControl, ValidationErrors } from '@angular/forms';
import { ToastService } from '../../core/services/toast.service';
import { MediaService } from '../../core/services/media.service';
import { TravelService } from '../../core/services/travel.service';
import { Router } from '@angular/router';

@Component({
  selector: 'app-create-edit-travel',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './create-edit-travel.component.html',
  styleUrl: './create-edit-travel.component.css',
})
export class CreateEditTravelComponent {
  private toast = inject(ToastService)
  private mediaService = inject(MediaService)
  private travelService = inject(TravelService)
  private router = inject(Router)

  isSubmitting = signal<boolean>(false);
  selectedImages = signal<{ url: string; file: File }[]>([]);
  maxImages = 6;
  maxFileSize = 2 * 1024 * 1024; // 2MB in bytes
  allowedMimeTypes = ['image/jpeg', 'image/png', 'image/webp'];

  travelForm = new FormGroup({
    title: new FormControl('', [Validators.required, Validators.maxLength(150)]),
    description: new FormControl('', [Validators.required, Validators.maxLength(2000)]),
    start_date: new FormControl('', [Validators.required, this.futureDateValidator]),
    end_date: new FormControl('', [Validators.required, this.futureDateValidator]),
    transportation_details: new FormControl('', [Validators.maxLength(1000)]),
    destinations: new FormArray([this.createDestinationGroup()], [Validators.required, Validators.maxLength(10)]),
    activities: new FormArray([], [Validators.maxLength(30)]),
    media_ids: new FormControl([])
  }, { validators: this.dateRangeValidator });

  get destinations(): FormArray {
    return this.travelForm.get('destinations') as FormArray;
  }

  get activities(): FormArray {
    return this.travelForm.get('activities') as FormArray;
  }

  createDestinationGroup(): FormGroup {
    return new FormGroup({
      location: new FormControl('', [Validators.required, Validators.maxLength(50)]),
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
    const files = this.selectedImages().map(img => img.file);

    const travelPayload: any = {
      ...formValue,
      start_date: formValue.start_date ? new Date(formValue.start_date).toISOString() : null,
      end_date: formValue.end_date ? new Date(formValue.end_date).toISOString() : null,
    };

    if (files.length > 0) {
      const formData = new FormData();
      files.forEach(file => {
        formData.append('media_files', file);
      });

      this.mediaService.submitMedia(formData).subscribe({
        next: (mediaResponse) => {
          travelPayload.media_ids = mediaResponse.map(media => media.id);
          this.submitToTravelService(travelPayload);
        },
        error: () => {
          this.isSubmitting.set(false);
        }
      });
    } else {
      this.submitToTravelService(travelPayload);
    }
  }

  private submitToTravelService(payload: any): void {
    this.travelService.submitTravel(payload).subscribe({
      next: (res) => {
        this.toast.show('success', 'Travel plan created successfully!');
        this.isSubmitting.set(false);
        this.router.navigateByUrl("/dashboard/travels")
      },
      error: () => {
        this.isSubmitting.set(false);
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
}
