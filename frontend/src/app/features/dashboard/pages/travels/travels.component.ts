import { Component, HostListener, inject, OnInit, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Pagination } from '../../../../core/interfaces/pagination.interface';
import { Travel } from '../../../../core/interfaces/travel.interface';
import { PaginationComponent } from "../../../../shared/components/pagination/pagination.component";
import { IsPastDatePipe } from '../../../../shared/pipes/is-past-date-pipe';
import { TruncatePipe } from '../../../../shared/pipes/truncate-pipe';
import { DateTimePipe } from '../../../../shared/pipes/date-time-pipe';
import { Confirmable } from '../../../../shared/decorators/confirm.decorator';
import { ToastService } from '../../../../core/services/toast.service';
import { TravelService } from '../../../../core/services/travel.service';

@Component({
  imports: [RouterLink, PaginationComponent, IsPastDatePipe, TruncatePipe, DateTimePipe],
  selector: 'app-travels',
  styleUrl: './travels.component.css',
  templateUrl: './travels.component.html',
})
export class TravelsComponent implements OnInit {
  private travelService = inject(TravelService)
  private route = inject(ActivatedRoute)
  private toast = inject(ToastService)

  activeDropDownId = signal<string | null>(null);
  data = signal<Pagination<Travel> | null>(null);
  page = signal(0);
  itemsPerPage = signal(10);

  ngOnInit(): void {
    const pageParam = Number(this.route.snapshot.queryParamMap.get('page'));

    this.page.set(
      Number.isInteger(pageParam) && pageParam >= 1
        ? pageParam - 1
        : 0
    );

    this.onFetchTravels()
  }

  onFetchTravels() {
    this.travelService.getTravels(this.itemsPerPage(), this.page()).subscribe(res => {
      this.data.set(res)
      if (this.page() >= this.data()?.totalPages!) {
        this.pageChange(this.data()?.totalPages! - 1)
      }
    })
  }

  pageChange(newPage: number) {
    this.page.set(newPage);
    this.onFetchTravels()
  }

  showOptions(event: Event, userId: string) {
    event.stopPropagation()
    if (userId == this.activeDropDownId()) {
      this.activeDropDownId.set(null)
    } else {
      this.activeDropDownId.set(userId)
    }
  }

  @Confirmable()
  onDeleteTravel(travelId: string) {
    this.travelService.deleteTravel(travelId).subscribe(res => {
      this.data.set({
        ...this.data()!,
        totalElements: this.data()?.totalElements! - 1,
        content: this.data()?.content.filter(d => d.id != travelId)!
      })
      this.toast.show('success', 'Travel deleted successfully.')
    })
  }

  @HostListener('document:click')
  hideOptions() {
    this.activeDropDownId.set(null)
  }

}
