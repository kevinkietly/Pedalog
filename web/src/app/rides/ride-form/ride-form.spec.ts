import { HttpErrorResponse } from '@angular/common/http';
import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';
import { BikeService } from '../../core/bike.service';
import { Bike, Ride, RideRequest } from '../../core/models';
import { RideService } from '../../core/ride.service';
import { RideForm } from './ride-form';

/*
 * Tests for Kevin's RideForm (milestone 5). They drive the page the way a user would: type into
 * the fields, pick a bike, press Save. So they only depend on the contract at the top of
 * ride-form.ts (formControlName attributes, data-testid="error-..." messages, role="alert"),
 * not on how the component is written inside.
 *
 * Today is faked as Thursday 17 December 2026.
 */

const bikes: Bike[] = [
  { id: 1, name: 'Test Roadie', type: 'ROAD', notes: null },
  { id: 2, name: 'Test Gravel', type: 'GRAVEL', notes: null },
];

const existingRide: Ride = {
  id: 7,
  date: '2026-12-12',
  distanceKm: 31.4,
  movingTimeMinutes: 75,
  elevationGainM: 410,
  notes: null,
  bikeId: 2,
  bikeName: 'Test Gravel',
};

@Component({ template: '' })
class StubPage {}

describe('RideForm', () => {
  let rideService: {
    get: ReturnType<typeof vi.fn>;
    create: ReturnType<typeof vi.fn>;
    update: ReturnType<typeof vi.fn>;
  };
  let bikeService: { list: ReturnType<typeof vi.fn> };

  /** Renders the form; pass an id for edit mode (/rides/:id/edit). */
  async function render(id?: number): Promise<ComponentFixture<RideForm>> {
    const fixture = TestBed.createComponent(RideForm);
    if (id !== undefined) {
      fixture.componentRef.setInput('id', id);
    }
    await fixture.whenStable();
    return fixture;
  }

  function query<T extends HTMLElement>(fixture: ComponentFixture<RideForm>, selector: string): T {
    return fixture.nativeElement.querySelector(selector) as T;
  }

  function control<T extends HTMLElement>(fixture: ComponentFixture<RideForm>, name: string): T {
    const el = query<T>(fixture, `[formControlName="${name}"]`);
    expect(el, `no element with formControlName="${name}"`).not.toBeNull();
    return el;
  }

  function errorFor(fixture: ComponentFixture<RideForm>, name: string): HTMLElement | null {
    return query(fixture, `[data-testid="error-${name}"]`);
  }

  /** Types into an input or textarea, then leaves it (blur), as a user would. */
  async function type(fixture: ComponentFixture<RideForm>, name: string, value: string) {
    const el = control<HTMLInputElement>(fixture, name);
    el.value = value;
    el.dispatchEvent(new Event('input'));
    el.dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  }

  async function pickBike(fixture: ComponentFixture<RideForm>, bikeName: string) {
    const select = control<HTMLSelectElement>(fixture, 'bikeId');
    const index = Array.from(select.options).findIndex((o) => o.text.includes(bikeName));
    expect(index, `no option for ${bikeName}`).toBeGreaterThanOrEqual(0);
    select.selectedIndex = index;
    select.dispatchEvent(new Event('change'));
    select.dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  }

  function saveButton(fixture: ComponentFixture<RideForm>): HTMLButtonElement {
    return query<HTMLButtonElement>(fixture, 'button[type="submit"]');
  }

  async function submit(fixture: ComponentFixture<RideForm>) {
    query<HTMLFormElement>(fixture, 'form').dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  async function fillValidRide(fixture: ComponentFixture<RideForm>) {
    await type(fixture, 'date', '2026-12-15');
    await type(fixture, 'distanceKm', '42.5');
    await type(fixture, 'movingTimeMinutes', '95');
    await type(fixture, 'elevationGainM', '380');
    await type(fixture, 'notes', 'Windy loop');
    await pickBike(fixture, 'Test Roadie');
  }

  const validRequest: RideRequest = {
    date: '2026-12-15',
    distanceKm: 42.5,
    movingTimeMinutes: 95,
    elevationGainM: 380,
    notes: 'Windy loop',
    bikeId: 1,
  };

  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['Date'] });
    vi.setSystemTime(new Date(2026, 11, 17, 10, 0));

    rideService = {
      get: vi.fn().mockReturnValue(of(existingRide)),
      create: vi.fn().mockReturnValue(of({ ...existingRide, id: 12 })),
      update: vi.fn().mockReturnValue(of(existingRide)),
    };
    bikeService = { list: vi.fn().mockReturnValue(of(bikes)) };

    TestBed.configureTestingModule({
      imports: [RideForm],
      providers: [
        provideRouter([{ path: 'rides/:id', component: StubPage }]),
        { provide: RideService, useValue: rideService },
        { provide: BikeService, useValue: bikeService },
      ],
    });
  });

  afterEach(() => vi.useRealTimers());

  describe('create (/rides/new)', () => {
    it('shows "New ride", lists the bikes and defaults the date to today', async () => {
      const fixture = await render();

      expect(fixture.nativeElement.textContent).toContain('New ride');
      const options = Array.from(control<HTMLSelectElement>(fixture, 'bikeId').options);
      expect(options.map((o) => o.text).join(' ')).toContain('Test Roadie');
      expect(options.map((o) => o.text).join(' ')).toContain('Test Gravel');
      expect(control<HTMLInputElement>(fixture, 'date').value).toBe('2026-12-17');
      expect(rideService.get).not.toHaveBeenCalled();
    });

    it('shows no errors before the user has touched anything', async () => {
      const fixture = await render();

      expect(fixture.nativeElement.querySelectorAll('[data-testid^="error-"]').length).toBe(0);
    });

    it('shows a field error once that field is left invalid', async () => {
      const fixture = await render();

      await type(fixture, 'distanceKm', '');

      expect(errorFor(fixture, 'distanceKm')).not.toBeNull();
      expect(errorFor(fixture, 'movingTimeMinutes')).toBeNull();
    });

    it('on Save with missing fields, shows every error and does not call the API', async () => {
      const fixture = await render();

      await submit(fixture);

      for (const name of ['distanceKm', 'movingTimeMinutes', 'elevationGainM', 'bikeId']) {
        expect(errorFor(fixture, name), `error-${name}`).not.toBeNull();
      }
      expect(rideService.create).not.toHaveBeenCalled();
    });

    it('mirrors the API rules: no future date, distance > 0, time >= 1, elevation >= 0', async () => {
      const fixture = await render();

      await type(fixture, 'date', '2026-12-18');
      await type(fixture, 'distanceKm', '0');
      await type(fixture, 'movingTimeMinutes', '0');
      await type(fixture, 'elevationGainM', '-5');
      await type(fixture, 'notes', 'x'.repeat(1001));

      for (const name of ['date', 'distanceKm', 'movingTimeMinutes', 'elevationGainM', 'notes']) {
        expect(errorFor(fixture, name), `error-${name}`).not.toBeNull();
      }

      await type(fixture, 'date', '2026-12-17'); // today is fine
      await type(fixture, 'elevationGainM', '0'); // a flat ride is fine
      expect(errorFor(fixture, 'date')).toBeNull();
      expect(errorFor(fixture, 'elevationGainM')).toBeNull();
    });

    it('creates the ride with numbers, not strings, then opens its detail page', async () => {
      const fixture = await render();
      await fillValidRide(fixture);

      await submit(fixture);

      expect(rideService.create).toHaveBeenCalledWith(validRequest);
      expect(rideService.update).not.toHaveBeenCalled();
      expect(TestBed.inject(Router).url).toBe('/rides/12');
    });

    it('disables Save while the request runs', async () => {
      const saved$ = new Subject<Ride>();
      rideService.create.mockReturnValue(saved$);
      const fixture = await render();
      await fillValidRide(fixture);
      expect(saveButton(fixture).disabled).toBe(false);

      await submit(fixture);
      expect(saveButton(fixture).disabled).toBe(true);

      saved$.next({ ...existingRide, id: 12 });
      saved$.complete();
      await fixture.whenStable();
      expect(TestBed.inject(Router).url).toBe('/rides/12');
    });

    it('shows the API error, stays on the form and lets the user try again', async () => {
      rideService.create.mockReturnValueOnce(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 400,
              statusText: 'Bad Request',
              error: { detail: 'distanceKm: must be greater than 0' },
            }),
        ),
      );
      const fixture = await render();
      await fillValidRide(fixture);

      await submit(fixture);

      const alert = query(fixture, '[role="alert"]');
      expect(alert.textContent).toContain('distanceKm: must be greater than 0');
      expect(TestBed.inject(Router).url).toBe('/');
      expect(saveButton(fixture).disabled).toBe(false);

      await submit(fixture);
      expect(rideService.create).toHaveBeenCalledTimes(2);
      expect(TestBed.inject(Router).url).toBe('/rides/12');
    });

    it('shows an error when the bikes cannot be loaded', async () => {
      bikeService.list.mockReturnValue(
        throwError(() => new HttpErrorResponse({ status: 0, statusText: 'Unknown Error' })),
      );

      const fixture = await render();

      expect(query(fixture, '[role="alert"]').textContent).toContain('Could not reach the API');
    });
  });

  describe('edit (/rides/:id/edit)', () => {
    it('shows "Edit ride" and fills the form from the saved ride', async () => {
      const fixture = await render(7);

      expect(rideService.get).toHaveBeenCalledWith(7);
      expect(fixture.nativeElement.textContent).toContain('Edit ride');
      expect(control<HTMLInputElement>(fixture, 'date').value).toBe('2026-12-12');
      expect(control<HTMLInputElement>(fixture, 'distanceKm').value).toBe('31.4');
      expect(control<HTMLInputElement>(fixture, 'movingTimeMinutes').value).toBe('75');
      expect(control<HTMLInputElement>(fixture, 'elevationGainM').value).toBe('410');
      const select = control<HTMLSelectElement>(fixture, 'bikeId');
      expect(select.options[select.selectedIndex].text).toContain('Test Gravel');
    });

    it('updates the ride, not creates one, then opens its detail page', async () => {
      const fixture = await render(7);

      await type(fixture, 'distanceKm', '33');
      await submit(fixture);

      expect(rideService.create).not.toHaveBeenCalled();
      expect(rideService.update).toHaveBeenCalledWith(
        7,
        expect.objectContaining({
          date: '2026-12-12',
          distanceKm: 33,
          movingTimeMinutes: 75,
          elevationGainM: 410,
          bikeId: 2,
        }),
      );
      expect(TestBed.inject(Router).url).toBe('/rides/7');
    });

    it('shows an error when the ride cannot be loaded', async () => {
      rideService.get.mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 404,
              statusText: 'Not Found',
              error: { detail: 'Ride 7 not found' },
            }),
        ),
      );

      const fixture = await render(7);

      expect(query(fixture, '[role="alert"]').textContent).toContain('Ride 7 not found');
    });
  });
});
