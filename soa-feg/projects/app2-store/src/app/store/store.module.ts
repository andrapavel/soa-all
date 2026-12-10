import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {StoreComponent} from './store.component';
import {RouterModule, Routes} from "@angular/router";
import {StoreDetailComponent} from './detail/detail.component';
import { MfeOrderComponentComponent } from './mfe-order-component/mfe-order-component.component';
import { StoreService } from './store.service';
import { DetailService } from './detail/details.service'
import { HttpClient, HttpClientModule, HttpHandler } from '@angular/common/http';
import {AUTH_INTERCEPTOR_PROVIDER} from "utils";

const routes: Routes = [
  {
    path: '',
    component: StoreComponent
  },
  {
    path: ':id',
    component: StoreDetailComponent,
  },
  {
    path: ':id/order',
    component: MfeOrderComponentComponent
  }

];

@NgModule({
  declarations: [
    StoreComponent,
    StoreDetailComponent,
    MfeOrderComponentComponent
  ],
  imports: [
    CommonModule,
    HttpClientModule,
    RouterModule.forChild(routes),
  ],
  providers: [
    StoreService,
    DetailService,
    HttpClient,
    AUTH_INTERCEPTOR_PROVIDER
  ]
})
export class StoreModule {
}
