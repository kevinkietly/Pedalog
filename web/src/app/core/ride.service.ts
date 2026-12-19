import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Ride, RideRequest } from './models';

/** Wraps the /api/rides endpoints. */
@Injectable({ providedIn: 'root' })
export class RideService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/rides';

  list(): Observable<Ride[]> {
    return this.http.get<Ride[]>(this.baseUrl);
  }

  get(id: number): Observable<Ride> {
    return this.http.get<Ride>(`${this.baseUrl}/${id}`);
  }

  create(request: RideRequest): Observable<Ride> {
    return this.http.post<Ride>(this.baseUrl, request);
  }

  update(id: number, request: RideRequest): Observable<Ride> {
    return this.http.put<Ride>(`${this.baseUrl}/${id}`, request);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
