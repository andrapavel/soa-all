import { Component, OnInit } from '@angular/core';
import { SneakerStore } from '../../assets/model/SneakerStore';
import { StoreService } from './store.service';
import { environment } from '../../environments/environment';

@Component({
  selector: 'pmo-store',
  templateUrl: './store.component.html',
  styleUrls: ['./store.component.less'],
})
export class StoreComponent implements OnInit {
  showItems = false;
  stores: SneakerStore[] = []
  imageUrl = environment.moduleFederationUrl.app2 + 'assets/sneaker-store.jpg';

  constructor(storeService: StoreService) {
    storeService.get_stores().subscribe(data => {
      this.stores = data
    })
  }

  ngOnInit(): void {
    setTimeout(() => {
      this.showItems = !this.showItems;
    }, 1000);
  }
}
