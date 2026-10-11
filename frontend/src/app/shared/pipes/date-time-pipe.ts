import { DatePipe } from '@angular/common';
import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'dateTime',
})
export class DateTimePipe implements PipeTransform {
  private datePipe = new DatePipe('en-US');

  transform(value: string | Date | null | undefined): string {
    if (!value) {
      return '';
    }

    return this.datePipe.transform(
      value,
      'MMM d, yyyy, HH:mm'
    ) ?? '';
  }
}
