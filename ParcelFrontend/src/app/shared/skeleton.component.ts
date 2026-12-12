import { Component, input } from '@angular/core';

/** Betöltés közbeni helykitöltő. */
@Component({
  selector: 'app-skeleton',
  template: `
    <div class="skeleton" aria-hidden="true"
         [style.width]="width()" [style.height]="height()" [class.rounded-full]="circle()"></div>
  `,
})
export class SkeletonComponent {
  readonly width = input('100%');
  readonly height = input('1rem');
  readonly circle = input(false);
}
