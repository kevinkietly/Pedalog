import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { WeekSummary, WeeklyStats } from './models';
import { StatsService } from './stats.service';

const stats: WeeklyStats = {
  weekStart: '2026-12-14',
  weekEnd: '2026-12-20',
  totalDistanceKm: 0,
  totalMovingTimeMinutes: 0,
  totalElevationM: 0,
  rideCount: 0,
  longestRide: null,
  distanceByBike: [],
};

describe('StatsService', () => {
  let service: StatsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(StatsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('gets a week with GET /api/stats/weekly?weekStart=', () => {
    let result: WeeklyStats | undefined;
    service.weekly('2026-12-14').subscribe((s) => (result = s));

    const req = http.expectOne('/api/stats/weekly?weekStart=2026-12-14');
    expect(req.request.method).toBe('GET');
    req.flush(stats);

    expect(result).toEqual(stats);
  });

  it('asks for a summary with POST /api/stats/weekly/summary?weekStart=', () => {
    const summary: WeekSummary = {
      weekStart: '2026-12-14',
      weekEnd: '2026-12-20',
      summary: 'A synthetic summary.',
    };
    let result: WeekSummary | undefined;
    service.summarize('2026-12-14').subscribe((s) => (result = s));

    const req = http.expectOne('/api/stats/weekly/summary?weekStart=2026-12-14');
    expect(req.request.method).toBe('POST');
    req.flush(summary);

    expect(result).toEqual(summary);
  });
});
