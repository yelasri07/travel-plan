import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'durationDays',
})
export class DurationDaysPipe implements PipeTransform {
  transform(start: Date | string, end: Date | string): number {
    if (!start || !end) return 0;
    const startDate = new Date(start);
    const endDate = new Date(end);
    const diffTime = Math.abs(endDate.getTime() - startDate.getTime());
    return Math.ceil(diffTime / (1000 * 60 * 60 * 24));
  }
}
