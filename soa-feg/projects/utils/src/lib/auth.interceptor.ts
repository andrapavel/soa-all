import {Injectable, Provider} from '@angular/core';
import {
  HTTP_INTERCEPTORS,
  HttpErrorResponse,
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest
} from '@angular/common/http';
import {Router} from '@angular/router';
import {Observable, throwError} from 'rxjs';
import {catchError} from 'rxjs/operators';
import {API_BASE_URL} from './api.config';
import {AuthStore} from './auth.store';

/**
 * Adds the JWT to calls going to our API gateway and sends the user to the login page when it is rejected.
 */
@Injectable()
export class AuthInterceptor implements HttpInterceptor {

  constructor(private router: Router) {
  }

  intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
    const isApiCall = req.url.startsWith(API_BASE_URL);
    const token = AuthStore.token();
    if (isApiCall && token) {
      req = req.clone({setHeaders: {Authorization: `Bearer ${token}`}});
    }

    return next.handle(req).pipe(
      catchError((err: HttpErrorResponse) => {
        if (isApiCall && err.status === 401 && !req.url.endsWith('/auth/login')) {
          AuthStore.clear();
          this.router.navigate(['/login'], {queryParams: {returnUrl: this.router.url}});
        }
        return throwError(err);
      })
    );
  }
}

export const AUTH_INTERCEPTOR_PROVIDER: Provider = {
  provide: HTTP_INTERCEPTORS,
  useClass: AuthInterceptor,
  multi: true
};
