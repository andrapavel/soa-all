import {Injectable} from '@angular/core';
import {ActivatedRouteSnapshot, CanActivate, Router, RouterStateSnapshot, UrlTree} from '@angular/router';
import {AuthStore} from 'utils';

@Injectable({providedIn: 'root'})
export class AuthGuard implements CanActivate {

  constructor(private router: Router) {
  }

  canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot): boolean | UrlTree {
    if (AuthStore.isLoggedIn()) {
      return true;
    }
    return this.router.createUrlTree(['/login'], {queryParams: {returnUrl: state.url}});
  }
}
