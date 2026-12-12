import { TestBed } from '@angular/core/testing';
import { StatusBadgeComponent } from './status-badge.component';

describe('StatusBadgeComponent', () => {
  it('magyar címkét és állapot szerinti színt jelenít meg', async () => {
    const fixture = TestBed.createComponent(StatusBadgeComponent);
    fixture.componentRef.setInput('status', 'EXPIRED');
    await fixture.whenStable();

    const badge = fixture.nativeElement.querySelector('span') as HTMLElement;
    expect(badge.textContent?.trim()).toBe('Lejárt');
    expect(badge.className).toContain('bg-danger-50');
  });
});
