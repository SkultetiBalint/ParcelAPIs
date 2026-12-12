import { formatDate } from '@angular/common';
import { LOCALE_ID, Pipe, PipeTransform, inject } from '@angular/core';

/**
 * Az API ISO-8601 UTC időpontjait (pl. "2026-03-02T10:15:30.000Z") a böngésző
 * helyi idejében, magyar formátumban jeleníti meg. Zónajelölés nélküli értéket
 * is UTC-ként értelmez.
 */
@Pipe({ name: 'utcDate' })
export class UtcDatePipe implements PipeTransform {
  private readonly locale = inject(LOCALE_ID);

  transform(value: string | null | undefined, format = 'yyyy.MM.dd. HH:mm'): string {
    if (!value) {
      return '–';
    }
    const hasZone = /([zZ]|[+-]\d{2}:?\d{2})$/.test(value);
    const date = new Date(hasZone ? value : `${value}Z`);
    return Number.isNaN(date.getTime()) ? '–' : formatDate(date, format, this.locale);
  }
}
