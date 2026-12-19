import { TestBed } from '@angular/core/testing';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of } from 'rxjs';
import { routes } from './app.routes';
import { RideService } from './core/ride.service';
import { RideDetail } from './rides/ride-detail/ride-detail';
import { RideList } from './rides/ride-list/ride-list';
import { PlaceholderPage } from './shared/placeholder-page';

describe('app routes', () => {
  let harness: RouterTestingHarness;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [
        provideRouter(routes, withComponentInputBinding()),
        { provide: RideService, useValue: { list: () => of([]), get: () => of(null) } },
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

  it('keeps /rides/new for the milestone 5 form, not the detail page', async () => {
    await harness.navigateByUrl('/rides/new', PlaceholderPage);
    expect(harness.routeNativeElement?.textContent).toContain('New ride');
  });

  it('keeps /rides/:id/edit for the milestone 5 form', async () => {
    await harness.navigateByUrl('/rides/3/edit', PlaceholderPage);
    expect(harness.routeNativeElement?.textContent).toContain('Edit ride');
  });

  it('keeps /stats for the milestone 5 stats page', async () => {
    await harness.navigateByUrl('/stats', PlaceholderPage);
    expect(harness.routeNativeElement?.textContent).toContain('Weekly stats');
  });

  it('sends unknown paths to the ride list', async () => {
    await harness.navigateByUrl('/nowhere', RideList);
  });
});
