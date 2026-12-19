import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { Ride } from '../../core/models';
import { RideService } from '../../core/ride.service';
import { RideList } from './ride-list';

function makeRide(id: number, date: string): Ride {
  return {
    id,
    date,
    distanceKm: 20 + id,
    movingTimeMinutes: 60 + id,
    elevationGainM: 100 * id,
    notes: null,
    bikeId: 1,
    bikeName: 'Test Gravel',
  };
}

describe('RideList', () => {
  let rideService: { list: ReturnType<typeof vi.fn> };

  async function render(): Promise<ComponentFixture<RideList>> {
    const fixture = TestBed.createComponent(RideList);
    await fixture.whenStable();
    return fixture;
  }

  function rowDates(fixture: ComponentFixture<RideList>): string[] {
    const rows = fixture.nativeElement.querySelectorAll('[data-testid="ride-row"]');
    return Array.from(rows as NodeListOf<HTMLElement>).map((row) =>
      row.querySelector('a')!.getAttribute('href')!,
    );
  }

  beforeEach(() => {
    rideService = { list: vi.fn() };
    TestBed.configureTestingModule({
      imports: [RideList],
      providers: [provideRouter([]), { provide: RideService, useValue: rideService }],
    });
  });

  it('shows a loading state until the rides arrive', async () => {
    const rides$ = new Subject<Ride[]>();
    rideService.list.mockReturnValue(rides$);

    const fixture = await render();
    expect(fixture.nativeElement.querySelector('[data-testid="loading"]')).not.toBeNull();

    rides$.next([makeRide(1, '2026-12-10')]);
    rides$.complete();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('[data-testid="loading"]')).toBeNull();
    expect(fixture.nativeElement.querySelectorAll('[data-testid="ride-row"]').length).toBe(1);
  });

  it('renders one row per ride, newest first, linking to the detail page', async () => {
    rideService.list.mockReturnValue(
      of([makeRide(1, '2026-12-01'), makeRide(3, '2026-12-14'), makeRide(2, '2026-12-07')]),
    );

    const fixture = await render();

    expect(rowDates(fixture)).toEqual(['/rides/3', '/rides/2', '/rides/1']);
    const firstRow = fixture.nativeElement.querySelector('[data-testid="ride-row"]') as HTMLElement;
    expect(firstRow.textContent).toContain('Test Gravel');
    expect(firstRow.textContent).toContain('23.00 km');
    expect(firstRow.textContent).toContain('1 h 3 min');
  });

  it('flips the date order when the date header is clicked', async () => {
    rideService.list.mockReturnValue(
      of([makeRide(1, '2026-12-01'), makeRide(3, '2026-12-14'), makeRide(2, '2026-12-07')]),
    );
    const fixture = await render();

    const sortButton = fixture.nativeElement.querySelector(
      '[data-testid="sort-date"]',
    ) as HTMLButtonElement;
    sortButton.click();
    await fixture.whenStable();
    expect(rowDates(fixture)).toEqual(['/rides/1', '/rides/2', '/rides/3']);

    sortButton.click();
    await fixture.whenStable();
    expect(rowDates(fixture)).toEqual(['/rides/3', '/rides/2', '/rides/1']);
  });

  it('shows an empty state when there are no rides', async () => {
    rideService.list.mockReturnValue(of([]));

    const fixture = await render();

    expect(fixture.nativeElement.querySelector('[data-testid="empty"]')).not.toBeNull();
    expect(fixture.nativeElement.querySelector('table')).toBeNull();
  });

  it('shows an error and retries when asked', async () => {
    rideService.list.mockReturnValueOnce(
      throwError(() => new HttpErrorResponse({ status: 0, statusText: 'Unknown Error' })),
    );
    const fixture = await render();

    const alert = fixture.nativeElement.querySelector('[role="alert"]') as HTMLElement;
    expect(alert.textContent).toContain('Could not reach the API');

    rideService.list.mockReturnValueOnce(of([makeRide(1, '2026-12-10')]));
    (fixture.nativeElement.querySelector('button') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeNull();
    expect(fixture.nativeElement.querySelectorAll('[data-testid="ride-row"]').length).toBe(1);
    expect(rideService.list).toHaveBeenCalledTimes(2);
  });
});
