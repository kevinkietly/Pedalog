import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Bike, BikeRequest } from './models';

/** Wraps the /api/bikes endpoints. */
@Injectable({ providedIn: 'root' })
export class BikeService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/bikes';

  list(): Observable<Bike[]> {
    return this.http.get<Bike[]>(this.baseUrl);
  }

  get(id: number): Observable<Bike> {
    return this.http.get<Bike>(`${this.baseUrl}/${id}`);
  }

  create(request: BikeRequest): Observable<Bike> {
    return this.http.post<Bike>(this.baseUrl, request);
  }

  update(id: number, request: BikeRequest): Observable<Bike> {
    return this.http.put<Bike>(`${this.baseUrl}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
