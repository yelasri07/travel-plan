import { Component, inject, OnInit, signal } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ManagerRankingService } from '../../../../core/services/manager-ranking.service';
import { ManagerRanking } from '../../../../core/interfaces/manager-ranking.interface';

@Component({
  selector: 'app-managers',
  standalone: true,
  imports: [CurrencyPipe, RouterLink],
  templateUrl: './managers.component.html',
})
export class ManagersComponent implements OnInit {
  private managerRankingService = inject(ManagerRankingService);

  loading = signal(true);
  managers = signal<ManagerRanking[]>([]);

  ngOnInit(): void {
    this.managerRankingService.getRanking().subscribe(ranking => {
      this.managers.set(ranking);
      this.loading.set(false);
    });
  }
}
