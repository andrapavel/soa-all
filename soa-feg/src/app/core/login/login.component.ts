import {Component} from '@angular/core';
import {FormBuilder, Validators} from '@angular/forms';
import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import {ActivatedRoute, Router} from '@angular/router';
import {API_BASE_URL, AuthSession, AuthStore} from 'utils';

@Component({
  selector: 'pmo-login',
  template: `
    <div class="max-w-sm mx-auto mt-10 p-6 bg-white rounded-lg shadow">
      <h1 class="text-2xl font-semibold mb-4">Sign in</h1>
      <form [formGroup]="form" (ngSubmit)="submit()" class="space-y-4">
        <div>
          <label class="block text-sm font-medium text-gray-700" for="username">Username</label>
          <input id="username" formControlName="username" autocomplete="username"
                 class="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2">
        </div>
        <div>
          <label class="block text-sm font-medium text-gray-700" for="password">Password</label>
          <input id="password" type="password" formControlName="password" autocomplete="current-password"
                 class="mt-1 block w-full border border-gray-300 rounded-md px-3 py-2">
        </div>
        <p *ngIf="error" class="text-red-600 text-sm">{{ error }}</p>
        <button type="submit" [disabled]="form.invalid || loading"
                class="w-full bg-red-500 hover:bg-red-600 disabled:opacity-50 text-white font-medium py-2 rounded-md">
          {{ loading ? 'Signing in...' : 'Sign in' }}
        </button>
      </form>
      <p class="text-xs text-gray-500 mt-4">Demo accounts: user / user123, admin / admin123</p>
    </div>
  `
})
export class LoginComponent {
  form = this.fb.group({
    username: ['', Validators.required],
    password: ['', Validators.required]
  });
  loading = false;
  error: string | null = null;

  constructor(private fb: FormBuilder,
              private http: HttpClient,
              private router: Router,
              private route: ActivatedRoute) {
  }

  submit(): void {
    this.loading = true;
    this.error = null;
    this.http.post<AuthSession>(`${API_BASE_URL}/auth/login`, this.form.value).subscribe(
      session => {
        AuthStore.save(session);
        const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
        // only allow in-app redirects
        this.router.navigateByUrl(returnUrl && returnUrl.startsWith('/') && !returnUrl.startsWith('//') ? returnUrl : '/home');
      },
      (err: HttpErrorResponse) => {
        this.loading = false;
        this.error = err.status === 401 ? 'Invalid username or password' : 'Login failed, is the backend running?';
      }
    );
  }
}
