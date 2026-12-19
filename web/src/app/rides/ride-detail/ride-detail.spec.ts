import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Subject, of, throwError } from 'rxjs';
import { Ride } from '../../core/models';
import { RideService } from '../../core/ride.service';
import { RideDetail } from './ride-detail';

const ride: Ride = {
  id: 7,
  date: '2026-12-14',
  distanceKm: 42.5,
  movingTimeMinutes: 95,
  elevationGainM: 1410,
  notes: 'Synthetic hill loop',
  bikeId: 1,
  bikeName: 'Test Roadie',
};

describe('RideDetail', () => {
  let rideService: { get: ReturnType<typeof vi.fn> };

  async function render(id: string): Promise<ComponentFixture<RideDetail>> {
    const fixture = TestBed.createComponent(RideDetail);
    fixture.componentRef.setInput('id', id);
    await fixture.whenStable();
    return fixture;
  }

  function text(fixture: ComponentFixture<RideDetail>, testId: string): string | undefined {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`)?.textContent?.trim();
  }

  beforeEach(() => {
    rideService = { get: vi.fn() };
    TestBed.configureTestingModule({
      imports: [RideDetail],
      providers: [provideRouter([]), { provide: RideService, useValue: rideService }],
    });
  });

  it('shows a loading state, then the ride', async () => {
    const ride$ = new Subject<Ride>();
    rideService.get.mockReturnValue(ride$);

    const fixture = await render('7');
    expect(text(fixture, 'loading')).toBe('Loading ride…');
    expect(rideService.get).toHaveBeenCalledWith(7);

    ride$.next(ride);
    ride$.complete();
    await fixture.whenStable();

    expect(text(fixture, 'loading')).toBeUndefined();
    expect(text(fixture, 'bike')).toBe('Test Roadie');
    expect(text(fixture, 'distance')).toBe('42.50 km');
    expect(text(fixture, 'time')).toBe('1 h 35 min');
    expect(text(fixture, 'elevation')).toBe('1,410 m');
    expect(text(fixture, 'notes')).toBe('Synthetic hill loop');
  });

  it('links to the edit page', async () => {
    rideService.get.mockReturnValue(of(ride));

    const fixture = await render('7');

    const links = Array.from(
      fixture.nativeElement.querySelectorAll('a') as NodeListOf<HTMLAnchorElement>,
    ).map((a) => a.getAttribute('href'));
    expect(links).toContain('/rides/7/edit');
  });

  it('shows "not found" when the API answers 404', async () => {
    rideService.get.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404, statusText: 'Not Found' })),
    );

    const fixture = await render('99');

    expect(text(fixture, 'not-found')).toBe('There is no ride with id 99.');
  });

  it('treats a non-numeric id as not found without calling the API', async () => {
    const fixture = await render('abc');

    expect(text(fixture, 'not-found')).toContain('There is no ride');
    expect(rideService.get).not.toHaveBeenCalled();
  });

  it('shows other errors with a retry button', async () => {
    rideService.get.mockReturnValueOnce(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 500,
            statusText: 'Internal Server Error',
            error: { detail: 'Database unavailable' },
          }),
      ),
    );
    const fixture = await render('7');

    expect(
      (fixture.nativeElement.querySelector('[role="alert"]') as HTMLElement).textContent,
    ).toContain('Database unavailable');

    rideService.get.mockReturnValueOnce(of(ride));
    (fixture.nativeElement.querySelector('button') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(text(fixture, 'bike')).toBe('Test Roadie');
  });

  it('gets its id from the route', async () => {
    rideService.get.mockReturnValue(of(ride));
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({
      providers: [
        { provide: RideService, useValue: rideService },
        provideRouter(
          [{ path: 'rides/:id', component: RideDetail }],
          // Same feature as app.config.ts: route params become component inputs.
          withComponentInputBinding(),
        ),
      ],
    });

    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/rides/7', RideDetail);

    expect(rideService.get).toHaveBeenCalledWith(7);
    expect(harness.routeNativeElement?.textContent).toContain('Test Roadie');
  });
});
