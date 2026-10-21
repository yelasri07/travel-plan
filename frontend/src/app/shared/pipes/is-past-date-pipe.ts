import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'isPastDate',
})
export class IsPastDatePipe implements PipeTransform {
  transform(date: string | Date | null | undefined): boolean {
    if (!date) return false;

    return new Date(date).getTime() < Date.now();
  }
}
