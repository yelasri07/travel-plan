import { Component, inject, OnInit, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { TitleCasePipe } from '@angular/common';
import { finalize } from 'rxjs';
import { ReportService } from '../../../../core/services/report.service';
import { ToastService } from '../../../../core/services/toast.service';
import { Report, ReportStatus, ReportTargetType } from '../../../../core/interfaces/report.interface';
import { Pagination } from '../../../../core/interfaces/pagination.interface';
import { PaginationComponent } from '../../../../shared/components/pagination/pagination.component';
import { DateTimePipe } from '../../../../shared/pipes/date-time-pipe';
import { EntityNameComponent } from '../../../../shared/components/entity-name/entity-name.component';

@Component({
  selector: 'app-reports',
  standalone: true,
  imports: [ReactiveFormsModule, TitleCasePipe, PaginationComponent, DateTimePipe, EntityNameComponent],
  templateUrl: './reports.component.html',
})
export class ReportsComponent implements OnInit {
  private reportService = inject(ReportService);
  private toast = inject(ToastService);

  statuses: ReportStatus[] = ['PENDING', 'UNDER_REVIEW', 'RESOLVED', 'DISMISSED'];
  targetTypes: ReportTargetType[] = ['MANAGER', 'TRAVELER', 'TRAVEL'];

  data = signal<Pagination<Report> | null>(null);
  loading = signal(true);
  page = signal(0);
  itemsPerPage = 10;

  statusFilter = signal<ReportStatus | ''>('');
  targetTypeFilter = signal<ReportTargetType | ''>('');

  selectedReport = signal<Report | null>(null);
  statusControl = new FormControl<ReportStatus>('PENDING', { nonNullable: true });
  noteControl = new FormControl('', { nonNullable: true });
  saving = signal(false);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.reportService.getAdminReports(
      this.itemsPerPage,
      this.page(),
      this.statusFilter() || undefined,
      this.targetTypeFilter() || undefined
    ).subscribe({
      next: res => {
        this.data.set(res);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  onStatusFilterChange(event: Event): void {
    this.statusFilter.set((event.target as HTMLSelectElement).value as ReportStatus | '');
    this.page.set(0);
    this.load();
  }

  onTargetTypeFilterChange(event: Event): void {
    this.targetTypeFilter.set((event.target as HTMLSelectElement).value as ReportTargetType | '');
    this.page.set(0);
    this.load();
  }

  pageChange(newPage: number): void {
    this.page.set(newPage);
    this.load();
  }

  openReport(report: Report): void {
    this.selectedReport.set(report);
    this.statusControl.setValue(report.status);
    this.noteControl.setValue(report.admin_note ?? '');
  }

  closeReport(): void {
    this.selectedReport.set(null);
  }

  saveStatus(): void {
    const report = this.selectedReport();
    if (!report || this.saving()) return;

    this.saving.set(true);
    this.reportService.updateReportStatus(report.id, {
      status: this.statusControl.value,
      admin_note: this.noteControl.value.trim()
    })
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: updated => {
          const current = this.data();
          if (current) {
            this.data.set({
              ...current,
              content: current.content.map(r => r.id === updated.id ? updated : r)
            });
          }
          this.toast.show('success', 'Report updated successfully.');
          this.closeReport();
        },
        error: err => {
          this.toast.show('error', err.error?.message || 'Failed to update report.');
        }
      });
  }
}
