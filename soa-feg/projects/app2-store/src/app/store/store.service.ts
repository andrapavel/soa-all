import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { SneakerStore } from '../../assets/model/SneakerStore';
import { Observable } from 'rxjs';
import { API_BASE_URL } from 'utils';

@Injectable()
export class StoreService {
  baseUrl:string = API_BASE_URL;

  constructor(private httpClient : HttpClient) {

  }

  get_stores(): Observable<SneakerStore[]> {
    return this.httpClient.get<SneakerStore[]>(this.baseUrl + '/store');
  }
}
