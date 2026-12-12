import { Component, ElementRef, Renderer2, effect, inject, input } from '@angular/core';

/** Lucide ikon leírása: [elem, attribútumok] párok listája (lucide csomag formátuma). */
export type IconNode = [tag: string, attrs: Record<string, string | number | undefined>][];

const SVG_NS = 'http://www.w3.org/2000/svg';

/**
 * Egyszerű SVG ikon. Csak a ténylegesen használt ikonok adatai kerülnek a csomagba
 * (a `lucide` csomag fa-rázható), és egyetlen közös komponens rajzolja ki őket.
 * Az ikon dekoratív (aria-hidden); a jelentést a gomb/hivatkozás szövege vagy aria-label-je adja.
 *
 * Használat: <svg [appIcon]="icons.Package" [size]="16"></svg>
 */
@Component({
  // eslint-disable-next-line @angular-eslint/component-selector -- SVG elemre illeszkedik, hogy ne legyen fölösleges burkoló elem
  selector: 'svg[appIcon]',
  template: '',
  host: {
    xmlns: SVG_NS,
    viewBox: '0 0 24 24',
    fill: 'none',
    stroke: 'currentColor',
    'stroke-width': '2',
    'stroke-linecap': 'round',
    'stroke-linejoin': 'round',
    'aria-hidden': 'true',
    focusable: 'false',
    class: 'shrink-0',
    '[attr.width]': 'size()',
    '[attr.height]': 'size()',
  },
})
export class IconComponent {
  readonly appIcon = input.required<IconNode>();
  readonly size = input<number | string>(24);

  private readonly host = inject<ElementRef<SVGSVGElement>>(ElementRef);
  private readonly renderer = inject(Renderer2);

  constructor() {
    effect(() => {
      const svg = this.host.nativeElement;
      for (const child of Array.from(svg.childNodes)) {
        this.renderer.removeChild(svg, child);
      }
      for (const [tag, attrs] of this.appIcon()) {
        const element = this.renderer.createElement(tag, 'svg');
        for (const [name, value] of Object.entries(attrs)) {
          if (value !== undefined) {
            this.renderer.setAttribute(element, name, String(value));
          }
        }
        this.renderer.appendChild(svg, element);
      }
    });
  }
}
