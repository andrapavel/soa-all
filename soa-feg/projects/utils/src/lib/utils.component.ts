import {Component, HostListener, OnInit} from '@angular/core';
import {Router} from '@angular/router';
import {AuthStore} from './auth.store';

@Component({
  selector: 'app-header',
  template: `
    <header>
      <nav class="bg-red-500 sticky top-0 z-50 w-full dark:bg-gray-700 mb-4">
        <div class="max-w-7xl mx-auto px-2 sm:px-6 lg:px-8">
          <div class="relative flex items-center justify-start sm:justify-center header-height-50">
            <svg
              class="flex sm:hidden cursor-pointer justify-start stroke-current text-white hover:text-nav-hover-red h-6 w-6"
              (click)="showMobileMenu = !showMobileMenu"
              xmlns="http://www.w3.org/2000/svg" fill="none"
              viewBox="0 0 24 24" stroke="currentColor" aria-hidden="true">
              <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 6h16M4 12h16M4 18h16"/>
            </svg>
            <div class="flex items-center flex-wrap justify-center pl-3 sm:items-stretch sm:justify-start">
              <div class="flex-shrink-0 flex items-center">
                <span [routerLink]="''" class="text-white text-lg cursor-pointer"> Get-my-sneaker.com</span>
              </div>
              <div class="hidden sm:block sm:ml-6 ">
                <div class="flex space-x-4">
                  <a routerLink="/home" routerLinkActive="bg-nav-menu-active"
                     class="border hover:bg-nav-hover-red hover:text-white cursor-pointer border-white-100 text-white px-3 py-2 rounded-md text-sm font-medium">Home</a>

                  <a routerLink="/stores" routerLinkActive="bg-nav-menu-active"
                     class="border border-white-100  text-white hover:bg-nav-hover-red  hover:text-white px-3 py-2 rounded-md text-sm font-medium">Store</a>

                  <a routerLink="/order/order-history" routerLinkActive="bg-nav-menu-active"
                     class="border border-white-100 text-white hover:bg-nav-hover-red  hover:text-white px-3 py-2 rounded-md text-sm font-medium">Order
                    History</a>

                  <a *ngIf="!username" routerLink="/login" routerLinkActive="bg-nav-menu-active"
                     class="border border-white-100 text-white hover:bg-nav-hover-red hover:text-white px-3 py-2 rounded-md text-sm font-medium">Login</a>

                  <span *ngIf="username" class="text-white px-3 py-2 text-sm font-medium">{{ username }}</span>
                  <a *ngIf="username" (click)="logout()"
                     class="border border-white-100 text-white hover:bg-nav-hover-red hover:text-white cursor-pointer px-3 py-2 rounded-md text-sm font-medium">Logout</a>
                </div>
              </div>

            </div>
          </div>
        </div>

        <!--Mobile Menu-->
        <div class="sm:hidden" id="mobile-menu" [hidden]="!showMobileMenu">
          <div class="px-2 pt-2 pb-3 space-y-1">
            <!-- Current: "bg-gray-900 text-white", Default: "text-gray-300 hover:bg-gray-700 hover:text-white" -->
            <a routerLink="/home" routerLinkActive="bg-nav-menu-active"
               class="text-white hover:bg-nav-hover-red block px-3 py-2 rounded-md text-base font-medium" aria-current="page">Home</a>

            <a routerLink="/stores" routerLinkActive="bg-nav-menu-active"
               class="text-gray-300 hover:bg-nav-hover-red hover:text-white block px-3 py-2 rounded-md text-base font-medium">Store</a>

            <a routerLink="/order/order-history" routerLinkActive="bg-nav-menu-active"
               class="text-gray-300 hover:bg-nav-hover-red hover:text-white block px-3 py-2 rounded-md text-base font-medium">Order
              History</a>

            <a *ngIf="!username" routerLink="/login"
               class="text-gray-300 hover:bg-nav-hover-red hover:text-white block px-3 py-2 rounded-md text-base font-medium">Login</a>
            <a *ngIf="username" (click)="logout()"
               class="text-gray-300 hover:bg-nav-hover-red hover:text-white cursor-pointer block px-3 py-2 rounded-md text-base font-medium">Logout ({{ username }})</a>
          </div>
        </div>
      </nav>
    </header>`,
  styles: []
})
export class UtilsComponent implements OnInit {
  showMobileMenu: boolean = false;
  username: string | null = null;

  constructor(private router: Router) {
  }

  ngOnInit(): void {
    this.refreshUser();
  }

  // login/logout in this tab, or in another tab (storage event)
  @HostListener('window:soa-auth-changed')
  @HostListener('window:storage')
  refreshUser(): void {
    this.username = AuthStore.session()?.username ?? null;
  }

  logout(): void {
    AuthStore.clear();
    this.router.navigate(['/home']);
  }

}
