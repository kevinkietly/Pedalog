import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { WeekSummary, WeeklyStats } from './models';

/** Wraps /api/stats/weekly. */
@Injectable({ providedIn: 'root' })
export class StatsService {
  private readonly http = inject(HttpClient);

  /** Stats for the seven days starting on `weekStart` (YYYY-MM-DD). */
  weekly(weekStart: string): Observable<WeeklyStats> {
    return this.http.get<WeeklyStats>('/api/stats/weekly', { params: { weekStart } });
  }

  /** Asks the API to have Claude summarize the same seven days. Takes a few seconds. */
  summarize(weekStart: string): Observable<WeekSummary> {
    return this.http.post<WeekSummary>('/api/stats/weekly/summary', null, {
      params: { weekStart },
    });
  }
}
