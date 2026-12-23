import { TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import { routes } from './app.routes';
import { RideService } from './core/ride.service';
import { RideDetail } from './rides/ride-detail/ride-detail';
import { RideList } from './rides/ride-list/ride-list';
import { BikeService } from './core/bike.service';
import { Ride, WeeklyStats } from './core/models';
import { StatsService } from './core/stats.service';
import { RideForm } from './rides/ride-form/ride-form';
import { StatsPage } from './stats/stats-page/stats-page';

const ride: Ride = {
  id: 3,
  date: '2026-12-12',
  distanceKm: 20,
  movingTimeMinutes: 60,
  elevationGainM: 100,
  notes: null,
  bikeId: 1,
  bikeName: 'Test Roadie',
};

const week: WeeklyStats = {
  weekStart: '2026-12-14',
  weekEnd: '2026-12-20',
  totalDistanceKm: 0,
  totalMovingTimeMinutes: 0,
  totalElevationM: 0,
  rideCount: 0,
  longestRide: null,
  distanceByBike: [],
};

describe('app routes', () => {
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        { provide: RideService, useValue: { list: () => of([]), get: () => of(ride) } },
        { provide: BikeService, useValue: { list: () => of([]) } },
        { provide: StatsService, useValue: { weekly: () => of(week) } },
      ],
    });
    harness = await RouterTestingHarness.create();
  });

  it('sends / to the ride list', async () => {
    await harness.navigateByUrl('/', RideList);
  });

  it('shows the ride list at /rides', async () => {
    await harness.navigateByUrl('/rides', RideList);
  });

  it('shows a ride at /rides/:id', async () => {
    await harness.navigateByUrl('/rides/3', RideDetail);
  });

  it('shows the ride form at /rides/new, not the detail page', async () => {
    const form = await harness.navigateByUrl('/rides/new', RideForm);
    expect(form.id()).toBeUndefined();
  });

  it('shows the ride form in edit mode at /rides/:id/edit', async () => {
    const form = await harness.navigateByUrl('/rides/3/edit', RideForm);
    expect(form.id()).toBe(3);
  });

  it('shows the stats page at /stats', async () => {
    await harness.navigateByUrl('/stats', StatsPage);
  });

  it('sends unknown paths to the ride list', async () => {
    await harness.navigateByUrl('/nowhere', RideList);
  });
});
