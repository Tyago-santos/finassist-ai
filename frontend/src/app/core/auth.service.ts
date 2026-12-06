import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, finalize, tap } from 'rxjs';
import { TokenResponse, User } from './models';

const ACCESS_KEY = 'fa.access';
const REFRESH_KEY = 'fa.refresh';
const USER_KEY = 'fa.user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  readonly user = signal<User | null>(readUser());
  readonly accessToken = signal<string | null>(localStorage.getItem(ACCESS_KEY));
  readonly isAuthenticated = computed(() => !!this.accessToken());
  readonly firstName = computed(() => (this.user()?.name || '').split(' ')[0] || 'você');

  private refreshRequest: Observable<TokenResponse> | null = null;

  login(email: string, password: string): Observable<TokenResponse> {
    return this.http.post<TokenResponse>('/api/auth/login', { email, password })
      .pipe(tap(response => this.store(response)));
  }

  register(name: string, email: string, password: string): Observable<TokenResponse> {
    return this.http.post<TokenResponse>('/api/auth/register', { name, email, password })
      .pipe(tap(response => this.store(response)));
  }

  refresh(): Observable<TokenResponse> {
    const refreshToken = localStorage.getItem(REFRESH_KEY);
    if (!refreshToken) {
      throw new Error('Sessão expirada.');
    }
    if (!this.refreshRequest) {
      this.refreshRequest = this.http.post<TokenResponse>('/api/auth/refresh', { refreshToken })
        .pipe(
          tap(response => this.store(response)),
          finalize(() => { this.refreshRequest = null; })
        );
    }
    return this.refreshRequest;
  }

  updateUser(user: User): void {
    this.user.set(user);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  logout(redirect = true): void {
    const refreshToken = localStorage.getItem(REFRESH_KEY);
    if (refreshToken) {
      this.http.post('/api/auth/logout', { refreshToken }).subscribe({ error: () => undefined });
    }
    localStorage.removeItem(ACCESS_KEY);
    localStorage.removeItem(REFRESH_KEY);
    localStorage.removeItem(USER_KEY);
    this.accessToken.set(null);
    this.user.set(null);
    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  private store(response: TokenResponse): void {
    localStorage.setItem(ACCESS_KEY, response.accessToken);
    localStorage.setItem(REFRESH_KEY, response.refreshToken);
    localStorage.setItem(USER_KEY, JSON.stringify(response.user));
    this.accessToken.set(response.accessToken);
    this.user.set(response.user);
  }
}

function readUser(): User | null {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) as User : null;
  } catch {
    return null;
  }
}
