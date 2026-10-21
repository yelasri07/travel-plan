import { Component, Inject } from '@angular/core';
import { MatDialogRef, MAT_DIALOG_DATA } from '@angular/material/dialog';
// Note: MatButtonModule and MatDialogModule imports are no longer needed for the UI

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  template: `
    <div class="bg-surface text-text font-poppins shadow-2xl overflow-hidden border border-border-subtle">
      
      <!-- Content Area -->
      <div class="p-6">
        <h2 class="text-xl font-semibold mb-2">{{ data.title }}</h2>
        <p class="text-dim leading-relaxed">{{ data.message }}</p>
      </div>
      
      <!-- Actions Area -->
      <div class="px-6 py-4 bg-page flex justify-end gap-3 border-t border-border-subtle">
        <button 
          (click)="onDismiss()" 
          class="px-4 cursor-pointer py-2 rounded-lg font-medium text-dim hover:text-text hover:bg-surface-high transition-colors focus:outline-none focus:ring-2 focus:ring-border">
          Cancel
        </button>
        <button 
          (click)="onConfirm()" 
          class="px-4 py-2 cursor-pointer rounded-lg font-medium text-white bg-danger hover:brightness-90 transition-all shadow-sm focus:outline-none focus:ring-2 focus:ring-danger focus:ring-offset-2 focus:ring-offset-surface">
          Confirm
        </button>
      </div>
      
    </div>
  `
})
export class ConfirmDialogComponent {
  constructor(
    public dialogRef: MatDialogRef<ConfirmDialogComponent>,
    @Inject(MAT_DIALOG_DATA) public data: { title: string; message: string }
  ) {}

  onConfirm(): void {
    this.dialogRef.close(true);
  }

  onDismiss(): void {
    this.dialogRef.close(false);
  }
}