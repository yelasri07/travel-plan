import { Component, HostListener, inject, OnInit, signal } from '@angular/core';
import { Travel } from '../../core/interfaces/travel.interface';
import { TravelService } from '../../core/services/travel.service';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { NotFoundComponent } from "../../shared/components/not-found/not-found.component";
import { CommonModule } from '@angular/common';
import { DurationDaysPipe } from '../../shared/pipes/duration-days-pipe';
import { ToastService } from '../../core/services/toast.service';
import { Confirmable } from '../../shared/decorators/confirm.decorator';
import { AuthService } from '../../core/services/auth.service';
import { BookingTravelComponent } from "../../shared/components/booking-travel/booking-travel.component";
import { TravelFeedbackComponent } from "../../shared/components/travel-feedback/travel-feedback.component";
import { ReportButtonComponent } from '../../shared/components/report-button/report-button.component';
import { EntityNameComponent } from '../../shared/components/entity-name/entity-name.component';

@Component({
  imports: [NotFoundComponent, CommonModule, DurationDaysPipe, RouterLink, BookingTravelComponent, TravelFeedbackComponent, ReportButtonComponent, EntityNameComponent],
  selector: 'app-travel',
  styleUrl: './travel.component.css',
  templateUrl: './travel.component.html',
})
export class TravelComponent implements OnInit {
  private authService = inject(AuthService)
  private travelService = inject(TravelService)
  private route = inject(ActivatedRoute)
  private router = inject(Router)
  private toast = inject(ToastService)

  currentUser = this.authService.currentUser()
  travel = signal<Travel | null>(null)
  notFoundTravel = signal<string | null>(null)
  isModalOpen = signal<boolean>(false);
  currentImageIndex = signal<number>(0);
  activeTab = signal<string>('Destinations');
  isVisibleOptions = signal(false);

  ngOnInit(): void {
    this.route.paramMap.subscribe(params => {
      const travelId = params.get('id')
      if (!travelId) {
        this.notFoundTravel.set('Whoops! travel not found')
        return;
      }

      this.fetchTravel(travelId);
    })
  }

  fetchTravel(travelId: string) {
    this.travelService.getTravel(travelId).subscribe({
      next: res => {
        this.travel.set(res)
      },
      error: err => {
        if (err.status == 404) {
          this.notFoundTravel.set(err.error.message)
        }

        throw err
      }
    })
  }

  get formattedLocations(): string {
    const t = this.travel();
    if (!t || !t.destinations) return '';
    return t.destinations.map(d => d.location).join(' - ');
  }

  openModal(index: number): void {
    this.currentImageIndex.set(index);
    this.isModalOpen.set(true);
    document.body.style.overflow = 'hidden';
  }

  closeModal(): void {
    this.isModalOpen.set(false);
    document.body.style.overflow = 'auto';
  }

  nextImage(event?: Event): void {
    event?.stopPropagation();
    const urls = this.travel()?.media_url || [];
    if (urls.length === 0) return;
    this.currentImageIndex.update(i => (i === urls.length - 1 ? 0 : i + 1));
  }

  prevImage(event?: Event): void {
    event?.stopPropagation();
    const urls = this.travel()?.media_url || [];
    if (urls.length === 0) return;
    this.currentImageIndex.update(i => (i === 0 ? urls.length - 1 : i - 1));
  }

  setActiveTab(tab: string) {
    this.activeTab.set(tab);
  }

  showOptions(event: Event) {
    event.stopPropagation()
    this.isVisibleOptions.update(p => !p)
  }

  @Confirmable()
  onDeleteTravel(travelId: string) {
    this.travelService.deleteTravel(travelId).subscribe(res => {
      this.toast.show('success', 'Travel deleted successfully.')
      this.router.navigateByUrl('/')
    })
  }

  @HostListener('document:click')
  hideOptions() {
    this.isVisibleOptions.set(false)
  }

}
