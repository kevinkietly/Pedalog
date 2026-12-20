import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Ride, RideRequest } from './models';
import { RideService } from './ride.service';

const ride: Ride = {
  id: 7,
  date: '2026-12-14',
  distanceKm: 42.5,
  movingTimeMinutes: 95,
  elevationGainM: 410,
  notes: 'Synthetic test ride',
  bikeId: 1,
  bikeName: 'Test Roadie',
};

const request: RideRequest = {
  date: '2026-12-14',
  distanceKm: 42.5,
  movingTimeMinutes: 95,
  elevationGainM: 410,
  notes: 'Synthetic test ride',
  bikeId: 1,
};

describe('RideService', () => {
  let service: RideService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(RideService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lists rides with GET /api/rides', () => {
    let result: Ride[] | undefined;
    service.list().subscribe((rides) => (result = rides));

    const req = http.expectOne('/api/rides');
    expect(req.request.method).toBe('GET');
    req.flush([ride]);

    expect(result).toEqual([ride]);
  });

  it('gets one ride with GET /api/rides/:id', () => {
    let result: Ride | undefined;
    service.get(7).subscribe((r) => (result = r));

    const req = http.expectOne('/api/rides/7');
    expect(req.request.method).toBe('GET');
    req.flush(ride);

    expect(result).toEqual(ride);
  });

  it('creates a ride with POST /api/rides', () => {
    service.create(request).subscribe();

    const req = http.expectOne('/api/rides');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush(ride, { status: 201, statusText: 'Created' });
  });

  it('updates a ride with PUT /api/rides/:id', () => {
    service.update(7, request).subscribe();

    const req = http.expectOne('/api/rides/7');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(request);
    req.flush(ride);
  });

  it('deletes a ride with DELETE /api/rides/:id', () => {
    service.delete(7).subscribe();

    const req = http.expectOne('/api/rides/7');
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
  });
});
