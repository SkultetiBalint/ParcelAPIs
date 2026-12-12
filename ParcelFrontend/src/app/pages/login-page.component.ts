import { Component, ElementRef, OnInit, inject, input, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { IconComponent } from '../shared/icon.component';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { extractApiErrorMessage } from '../shared/error.util';
import { Icons } from '../shared/icons';

@Component({
  selector: 'app-login-page',
  imports: [ReactiveFormsModule, IconComponent],
  templateUrl: './login-page.component.html',
  styleUrl: './login-page.component.css',
})
export class LoginPageComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  /** Query paraméterek (withComponentInputBinding). */
  readonly returnUrl = input<string>();
  readonly reason = input<string>();

  protected readonly icons = Icons;
  protected readonly form = inject(FormBuilder).nonNullable.group({
    username: ['', [Validators.required, Validators.maxLength(64)]],
    password: ['', [Validators.required, Validators.maxLength(128)]],
  });
  protected readonly submitting = signal(false);
  protected readonly submitted = signal(false);
  protected readonly showPassword = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly activeApmCount = signal<number | null>(null);
  private readonly passwordInput = viewChild<ElementRef<HTMLInputElement>>('passwordInput');

  ngOnInit(): void {
    this.api.activeApmCount().subscribe({
      next: (response) => this.activeApmCount.set(response.count),
      error: () => this.activeApmCount.set(null),
    });
  }

  protected invalid(name: 'username' | 'password'): boolean {
    return this.submitted() && this.form.controls[name].invalid;
  }

  protected async submit(): Promise<void> {
    this.submitted.set(true);
    this.errorMessage.set(null);
    if (this.form.invalid) {
      return;
    }
    this.submitting.set(true);
    try {
      const { username, password } = this.form.getRawValue();
      await this.auth.login({ username: username.trim(), password });
      await this.router.navigateByUrl(this.safeReturnUrl() ?? this.auth.homeUrl());
    } catch (err) {
      this.errorMessage.set(extractApiErrorMessage(err, 'A bejelentkezés nem sikerült.'));
      // A jelszót biztonsági okból töröljük; a kiürített mező ne jelezzen „kötelező” hibát,
      // a fókusz pedig kerüljön rá, hogy azonnal újra lehessen próbálni.
      this.form.controls.password.reset();
      this.submitted.set(false);
      this.passwordInput()?.nativeElement.focus();
    } finally {
      this.submitting.set(false);
    }
  }

  /** Csak az alkalmazáson belüli címre irányítunk vissza (nyílt átirányítás ellen). */
  private safeReturnUrl(): string | null {
    const url = this.returnUrl();
    return url && url.startsWith('/') && !url.startsWith('//') && !url.startsWith('/login') ? url : null;
  }
}
