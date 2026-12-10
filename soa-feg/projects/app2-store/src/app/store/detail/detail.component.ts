import { Component, OnInit } from '@angular/core';
import { SneakerStore } from '../../../assets/model/SneakerStore';
import { ActivatedRoute } from '@angular/router'
import { DetailService } from './details.service';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'pmo-detail',
  templateUrl: './detail.component.html',
  styleUrls: ['./detail.component.less']
})
export class StoreDetailComponent implements OnInit {

  store: SneakerStore;
  imageUrl = environment.moduleFederationUrl.app2 + 'assets/red-97.png';
  bannerUrl = environment.moduleFederationUrl.app2 + 'assets/images/1-banner.jpg';

  constructor(private route : ActivatedRoute, private service: DetailService) {
    this.route.params
  	  .subscribe((params : any) => {
        service.get_store_by_id(params['id']).subscribe(data => this.store = data)
      });
  }

  ngOnInit(): void {
  }

}
