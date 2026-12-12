import { utilizationPercent, utilizationTone } from './format';

describe('format', () => {
  it('kihasználtság százalékban, egy tizedesre', () => {
    expect(utilizationPercent(1, 3)).toBe(33.3);
    expect(utilizationPercent(5, 0)).toBe(0);
    expect(utilizationPercent(12, 10)).toBe(100);
  });

  it('kihasználtság színe', () => {
    expect(utilizationTone(95)).toBe('danger');
    expect(utilizationTone(70)).toBe('warning');
    expect(utilizationTone(10)).toBe('success');
  });
});
