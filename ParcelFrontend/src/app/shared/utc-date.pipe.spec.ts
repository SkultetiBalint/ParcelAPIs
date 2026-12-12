import { registerLocaleData } from '@angular/common';
import localeHu from '@angular/common/locales/hu';
import { LOCALE_ID } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { UtcDatePipe } from './utc-date.pipe';

describe('UtcDatePipe', () => {
  let pipe: UtcDatePipe;

  beforeEach(() => {
    registerLocaleData(localeHu);
    TestBed.configureTestingModule({ providers: [UtcDatePipe, { provide: LOCALE_ID, useValue: 'hu-HU' }] });
    pipe = TestBed.inject(UtcDatePipe);
  });

  it('UTC időpontot helyi időként formáz', () => {
    const value = '2026-03-02T10:15:00.000Z';
    const local = new Date(value);
    const expected = `${local.getFullYear()}.${String(local.getMonth() + 1).padStart(2, '0')}.${String(local.getDate()).padStart(2, '0')}. ${String(local.getHours()).padStart(2, '0')}:15`;
    expect(pipe.transform(value)).toBe(expected);
  });

  it('zóna nélküli értéket is UTC-ként értelmez', () => {
    expect(pipe.transform('2026-03-02T10:15:00')).toBe(pipe.transform('2026-03-02T10:15:00Z'));
  });

  it('hiányzó vagy hibás értékre gondolatjelet ad', () => {
    expect(pipe.transform(null)).toBe('–');
    expect(pipe.transform('nem dátum')).toBe('–');
  });
});
