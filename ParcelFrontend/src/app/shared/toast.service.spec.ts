import { TestBed } from '@angular/core/testing';
import { ToastService } from './toast.service';

describe('ToastService', () => {
  let service: ToastService;

  beforeEach(() => {
    vi.useFakeTimers();
    service = TestBed.inject(ToastService);
  });
  afterEach(() => vi.useRealTimers());

  it('megjeleníti, majd a megadott idő után eltünteti az üzenetet', () => {
    service.success('Kész', 'Mentve');
    service.info('Infó');
    service.warning('Figyelem');
    expect(service.toasts().map((t) => t.tone)).toEqual(['success', 'info', 'warning']);

    vi.advanceTimersByTime(4600);
    expect(service.toasts()).toHaveLength(0);
  });

  it('a hibaüzenet tovább látszik, és kézzel is bezárható', () => {
    service.error('Hiba', 'Részletek');
    vi.advanceTimersByTime(4600);
    expect(service.toasts()).toHaveLength(1);

    service.dismiss(service.toasts()[0].id);
    expect(service.toasts()).toHaveLength(0);
  });

  it('clear mindent töröl', () => {
    service.info('a');
    service.info('b');
    service.clear();
    expect(service.toasts()).toEqual([]);
  });
});
