import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { WeeklyStats } from '../../core/models';
import { StatsService } from '../../core/stats.service';
import { StatsPage } from './stats-page';

function emptyWeek(weekStart: string, weekEnd: string): WeeklyStats {
  return {
    weekStart,
    weekEnd,
    totalDistanceKm: 0,
    totalMovingTimeMinutes: 0,
    totalElevationM: 0,
    rideCount: 0,
    longestRide: null,
    distanceByBike: [],
  };
}

const busyWeek: WeeklyStats = {
  weekStart: '2026-12-14',
  weekEnd: '2026-12-20',
  totalDistanceKm: 87.5,
  totalMovingTimeMinutes: 215,
  totalElevationM: 1240,
  rideCount: 3,
  longestRide: { id: 9, date: '2026-12-19', distanceKm: 52.25 },
  distanceByBike: [
    { bikeId: 2, bikeName: 'Test Gravel', distanceKm: 60 },
    { bikeId: 1, bikeName: 'Test Roadie', distanceKm: 27.5 },
  ],
};

describe('StatsPage', () => {
  let statsService: { weekly: ReturnType<typeof vi.fn>; summarize: ReturnType<typeof vi.fn> };

  async function render(): Promise<ComponentFixture<StatsPage>> {
    const fixture = TestBed.createComponent(StatsPage);
    await fixture.whenStable();
    return fixture;
  }

  function el(fixture: ComponentFixture<StatsPage>, testId: string): HTMLElement {
    return fixture.nativeElement.querySelector(`[data-testid="${testId}"]`);
  }

  beforeEach(() => {
    // Thursday 17 December 2026. Only Date is faked, so Angular's own timers still run.
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 11, 17, 10, 0));

    statsService = { weekly: vi.fn().mockReturnValue(of(busyWeek)), summarize: vi.fn() };
    TestBed.configureTestingModule({
      imports: [StatsPage],
      providers: [provideRouter([]), { provide: StatsService, useValue: statsService }],
    });
  });

  afterEach(() => vi.useRealTimers());

  it('opens on the current week, starting Monday', async () => {
    const fixture = await render();

    expect(statsService.weekly).toHaveBeenCalledWith('2026-12-14');
    expect(el(fixture, 'week-range').textContent).toContain('Mon 14 Dec');
    expect(el(fixture, 'week-range').textContent).toContain('Sun 20 Dec 2026');
  });

  it("shows the week's totals, longest ride and distance per bike", async () => {
    const fixture = await render();

    expect(el(fixture, 'total-distance').textContent).toContain('87.5 km');
    expect(el(fixture, 'total-time').textContent).toContain('3 h 35 min');
    expect(el(fixture, 'total-elevation').textContent).toContain('1,240 m');
    expect(el(fixture, 'ride-count').textContent).toContain('3');

    const longest = el(fixture, 'longest-ride');
    expect(longest.textContent).toContain('52.25 km');
    expect(longest.querySelector('a')!.getAttribute('href')).toBe('/rides/9');

    const rows = fixture.nativeElement.querySelectorAll('[data-testid="bike-row"]');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Test Gravel');
    expect(rows[0].textContent).toContain('60 km');
    expect(rows[1].textContent).toContain('Test Roadie');
  });

  it('shows an empty state for a week with no rides', async () => {
    statsService.weekly.mockReturnValue(of(emptyWeek('2026-12-14', '2026-12-20')));

    const fixture = await render();

    expect(el(fixture, 'empty')).not.toBeNull();
    expect(el(fixture, 'total-distance')).toBeNull();
    expect(el(fixture, 'summarize')).toBeNull();
  });

  it('offers a summary of the shown week, and only asks for it on click', async () => {
    statsService.summarize.mockReturnValue(
      of({ weekStart: '2026-12-14', weekEnd: '2026-12-20', summary: 'A synthetic summary.' }),
    );
    const fixture = await render();
    expect(statsService.summarize).not.toHaveBeenCalled();

    (el(fixture, 'summarize') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(statsService.summarize).toHaveBeenCalledWith('2026-12-14');
    expect(el(fixture, 'summary').textContent).toContain('A synthetic summary.');
  });

  it('moves back and forward a week, but not past the current week', async () => {
    const fixture = await render();
    const next = el(fixture, 'next-week') as HTMLButtonElement;
    expect(next.disabled).toBe(true);

    (el(fixture, 'previous-week') as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(statsService.weekly).toHaveBeenLastCalledWith('2026-12-07');
    expect(next.disabled).toBe(false);

    next.click();
    await fixture.whenStable();
    expect(statsService.weekly).toHaveBeenLastCalledWith('2026-12-14');
    expect(next.disabled).toBe(true);
  });

  it('snaps a picked date to the Monday of its week', async () => {
    const fixture = await render();

    const dateBox = el(fixture, 'week-date') as HTMLInputElement;
    dateBox.value = '2026-11-26'; // a Thursday
    dateBox.dispatchEvent(new Event('change'));
    await fixture.whenStable();

    expect(statsService.weekly).toHaveBeenLastCalledWith('2026-11-23');
    expect(dateBox.value).toBe('2026-11-23');
  });

  it('shows a loading state until the stats arrive', async () => {
    const stats$ = new Subject<WeeklyStats>();
    statsService.weekly.mockReturnValue(stats$);

    const fixture = await render();
    expect(el(fixture, 'loading')).not.toBeNull();

    stats$.next(busyWeek);
    stats$.complete();
    await fixture.whenStable();
    expect(el(fixture, 'loading')).toBeNull();
    expect(el(fixture, 'ride-count')).not.toBeNull();
  });

  it('ignores a slow answer for a week the user has already left', async () => {
    const thisWeek$ = new Subject<WeeklyStats>();
    statsService.weekly
      .mockReturnValueOnce(thisWeek$)
      .mockReturnValueOnce(of(emptyWeek('2026-12-07', '2026-12-13')));
    const fixture = await render();

    (el(fixture, 'previous-week') as HTMLButtonElement).click();
    await fixture.whenStable();
    thisWeek$.next(busyWeek); // arrives late, after the user moved on
    await fixture.whenStable();

    expect(el(fixture, 'empty')).not.toBeNull();
    expect(el(fixture, 'ride-count')).toBeNull();
  });

  it('shows an error and retries when asked', async () => {
    statsService.weekly.mockReturnValueOnce(
      throwError(() => new HttpErrorResponse({ status: 0, statusText: 'Unknown Error' })),
    );
    const fixture = await render();

    const alert = fixture.nativeElement.querySelector('[role="alert"]') as HTMLElement;
    expect(alert.textContent).toContain('Could not reach the API');

    const retry = Array.from(
      fixture.nativeElement.querySelectorAll('button') as HTMLButtonElement[],
    ).find((b) => b.textContent?.includes('Try again'))!;
    retry.click();
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeNull();
    expect(statsService.weekly).toHaveBeenCalledTimes(2);
  });
});
