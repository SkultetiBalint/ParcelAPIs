/** Kihasználtság (%) egy tizedesre kerekítve; 0 kapacitásnál 0. */
export function utilizationPercent(load: number, capacity: number): number {
  if (!capacity) {
    return 0;
  }
  return Math.min(100, Math.round((load / capacity) * 1000) / 10);
}

/** Kihasználtság színe: ≥90% piros, ≥70% sárga, egyébként zöld. */
export function utilizationTone(percent: number): 'danger' | 'warning' | 'success' {
  if (percent >= 90) {
    return 'danger';
  }
  return percent >= 70 ? 'warning' : 'success';
}
