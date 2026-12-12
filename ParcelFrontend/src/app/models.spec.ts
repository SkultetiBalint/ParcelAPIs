import { canTransition, PARCEL_STATUS_LABEL, PARCEL_TRANSITIONS, ParcelStatus } from './models';

describe('csomag-állapotgép (a backend ParcelStatusEnum tükre)', () => {
  it.each<[ParcelStatus, ParcelStatus, boolean]>([
    ['REGISTERED', 'IN_TRANSIT', true],
    ['REGISTERED', 'READY_FOR_PICKUP', true],
    ['AT_DEPOT', 'IN_TRANSIT', false],
    ['READY_FOR_PICKUP', 'PICKED_UP', true],
    ['READY_FOR_PICKUP', 'RETURNED', false],
    ['EXPIRED', 'RETURNED', true],
    ['PICKED_UP', 'RETURNED', false],
  ])('%s → %s: %s', (from, to, allowed) => {
    expect(canTransition(from, to)).toBe(allowed);
  });

  it('minden állapotnak van magyar címkéje és átmenet-listája', () => {
    for (const status of Object.keys(PARCEL_TRANSITIONS) as ParcelStatus[]) {
      expect(PARCEL_STATUS_LABEL[status]).toBeTruthy();
    }
    expect(Object.keys(PARCEL_TRANSITIONS)).toHaveLength(7);
  });
});
