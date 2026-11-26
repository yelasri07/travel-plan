import { Component, inject, OnInit, signal } from '@angular/core';
import { Travel } from '../../../../core/interfaces/travel.interface';
import { Pagination } from '../../../../core/interfaces/pagination.interface';
import { ActivatedRoute } from '@angular/router';
import { TravelService } from '../../../../core/services/travel.service';
import { PaginationComponent } from '../../../../shared/components/pagination/pagination.component';
import { TravelCardComponent } from '../../../../shared/components/travel-card/travel-card.component';

@Component({
  imports: [PaginationComponent, TravelCardComponent],
  selector: 'app-travels',
  styleUrl: './travels.component.css',
  templateUrl: './travels.component.html',
})
export class TravelsComponent implements OnInit {
  private route = inject(ActivatedRoute)
  private travelService = inject(TravelService)

  userProfileId = signal<string | null>(null);

  travels = signal<Pagination<Travel> | null>(null)
  page = signal(0);
  itemsPerPage = signal(10);
  loading = signal(true);

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const profileId = params.get('id');
      if (!profileId) {
        return;
      }

      this.userProfileId.set(profileId);
    });

    if (!this.userProfileId()) return;

    const pageParam = Number(this.route.snapshot.queryParamMap.get('page'));
    this.page.set(
      Number.isInteger(pageParam) && pageParam >= 1
        ? pageParam - 1
        : 0
    );

    this.onFetchTravels()
  }

  private onFetchTravels() {
    const userId = this.userProfileId();
    if (!userId) return;

    this.loading.set(true);

    this.travelService.getUserTravels(userId, this.itemsPerPage(), this.page()).subscribe({
      next: res => {
        this.travels.set(res)
        this.loading.set(false);
        if (res.totalPages > 0 && this.page() >= res.totalPages) {
          this.pageChange(res.totalPages - 1);
        }
      },
      error: err => {
        this.loading.set(false);
        throw err
      }
    })
  }

  pageChange(newPage: number) {
    this.page.set(newPage);
    this.onFetchTravels()
  }

}
