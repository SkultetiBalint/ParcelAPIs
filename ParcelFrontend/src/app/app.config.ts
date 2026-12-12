import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeHu from '@angular/common/locales/hu';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor, unauthorizedInterceptor } from './http.interceptors';

registerLocaleData(localeHu);

/**
 * Alkalmazás-konfiguráció. Zone.js nélküli (zoneless) változásérzékelés:
 * a felület állapota signalokban van, a sablonok ezekre frissülnek.
 */
export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(
      routes,
      withComponentInputBinding(),
      withInMemoryScrolling({ scrollPositionRestoration: 'top' }),
    ),
    provideHttpClient(withInterceptors([authInterceptor, unauthorizedInterceptor])),
    { provide: LOCALE_ID, useValue: 'hu-HU' },
  ],
};
