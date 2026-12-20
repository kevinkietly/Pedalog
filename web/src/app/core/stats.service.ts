import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { WeeklyStats } from './models';

/** Wraps GET /api/stats/weekly. */
@Injectable({ providedIn: 'root' })
export class StatsService {
  private readonly http = inject(HttpClient);

  /** Stats for the seven days starting on `weekStart` (YYYY-MM-DD). */
  weekly(weekStart: string): Observable<WeeklyStats> {
    return this.http.get<WeeklyStats>('/api/stats/weekly', { params: { weekStart } });
  }
}
