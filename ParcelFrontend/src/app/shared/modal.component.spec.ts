import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ModalComponent } from './modal.component';

@Component({
  imports: [ModalComponent],
  template: `
    @if (open()) {
      <app-modal title="Teszt ablak" subtitle="Alcím" (closed)="open.set(false)">
        <input id="first" />
      </app-modal>
    }
  `,
})
class HostComponent {
  readonly open = signal(true);
}

describe('ModalComponent', () => {
  it('akadálymentes dialógus: role, aria-modal, cím; Escape bezárja', async () => {
    const fixture = TestBed.createComponent(HostComponent);
    await fixture.whenStable();
    const dialog = fixture.nativeElement.querySelector('[role="dialog"]') as HTMLElement;

    expect(dialog.getAttribute('aria-modal')).toBe('true');
    const titleId = dialog.getAttribute('aria-labelledby')!;
    expect(fixture.nativeElement.querySelector(`#${titleId}`).textContent).toContain('Teszt ablak');

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).toBeNull();
  });

  it('a bezáró gomb is bezárja', async () => {
    const fixture = TestBed.createComponent(HostComponent);
    await fixture.whenStable();

    (fixture.nativeElement.querySelector('button[aria-label="Ablak bezárása"]') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(fixture.componentInstance.open()).toBe(false);
  });
});
