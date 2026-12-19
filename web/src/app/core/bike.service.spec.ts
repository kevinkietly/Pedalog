import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { BikeService } from './bike.service';
import { Bike, BikeRequest } from './models';

const bike: Bike = { id: 1, name: 'Test Roadie', type: 'ROAD', notes: null };
const request: BikeRequest = { name: 'Test Roadie', type: 'ROAD', notes: null };

describe('BikeService', () => {
  let service: BikeService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(BikeService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lists bikes with GET /api/bikes', () => {
    let result: Bike[] | undefined;
    service.list().subscribe((bikes) => (result = bikes));

    const req = http.expectOne('/api/bikes');
    expect(req.request.method).toBe('GET');
    req.flush([bike]);

    expect(result).toEqual([bike]);
  });

  it('gets one bike with GET /api/bikes/:id', () => {
    let result: Bike | undefined;
    service.get(1).subscribe((b) => (result = b));

    const req = http.expectOne('/api/bikes/1');
    expect(req.request.method).toBe('GET');
    req.flush(bike);

    expect(result).toEqual(bike);
  });

  it('creates, updates and deletes bikes', () => {
    service.create(request).subscribe();
    const create = http.expectOne({ method: 'POST', url: '/api/bikes' });
    expect(create.request.body).toEqual(request);
    create.flush(bike, { status: 201, statusText: 'Created' });

    service.update(1, request).subscribe();
    const update = http.expectOne({ method: 'PUT', url: '/api/bikes/1' });
    expect(update.request.body).toEqual(request);
    update.flush(bike);

    service.delete(1).subscribe();
    http.expectOne({ method: 'DELETE', url: '/api/bikes/1' }).flush(null, {
      status: 204,
      statusText: 'No Content',
    });
  });
});
