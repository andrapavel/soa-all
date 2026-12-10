import {NgModule} from '@angular/core';
import {CommonModule} from '@angular/common';
import {UtilsComponent} from './utils.component';
import {RouterModule} from "@angular/router";


@NgModule({
  declarations: [
    UtilsComponent
  ],
  imports: [
    CommonModule,
    RouterModule,
  ],
  exports: [
    UtilsComponent
  ]
})
export class UtilsModule {
}
