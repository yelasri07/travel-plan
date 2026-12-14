import { Component, input } from '@angular/core';
import { Travel } from '../../../core/interfaces/travel.interface';
import { RouterLink } from '@angular/router';
import { DatePipe, TitleCasePipe } from '@angular/common';

@Component({
  imports: [DatePipe, TitleCasePipe, RouterLink],
  selector: 'app-travel-card',
  styleUrl: './travel-card.component.css',
  templateUrl: './travel-card.component.html',
})
export class TravelCardComponent {

  travels = input<Travel[] | null>(null);

}
