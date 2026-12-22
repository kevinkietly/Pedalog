import { Component, inject, input, numberAttribute, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { BikeService } from '../../core/bike.service';
import { RideService } from '../../core/ride.service';
import { today } from '../../shared/week';
import { Bike, RideRequest } from '../../core/models';
import { errorMessage } from '../../core/api-error';

const notInFuture: ValidatorFn = (control) => control.value > today() ? { future: true } : null;

/**
 * /rides/new and /rides/:id/edit: one reactive form for both. Kevin writes this component
 * (milestone 5). ride-form.spec.ts says what it must do, and the hints below say where to start.
 *
 * The page contract the tests rely on (so the template is free to look however you like):
 * - a <form> whose submit runs the save; the Save button is type="submit" and stays enabled while
 *   the form is invalid, but is disabled while a save request is running
 * - inputs with formControlName date (type="date"), distanceKm, movingTimeMinutes and
 *   elevationGainM (type="number"), notes (<textarea>), and a <select> for bikeId
 * - one error message element per field, data-testid="error-<field>" (error-date,
 *   error-distanceKm, ...), shown only once that field is touched or a submit was tried
 * - an element with role="alert" for an API error (bikes, ride or save)
 */
@Component({
  selector: 'app-ride-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './ride-form.html',
  styleUrl: './ride-form.css',
})
export class RideForm {
  private readonly rideService = inject(RideService);
  private readonly bikeService = inject(BikeService);
  private readonly router = inject(Router);

  /**
   * ":id" from /rides/:id/edit, passed in by withComponentInputBinding (see ride-detail.ts).
   * On /rides/new there is no ":id", so this stays undefined: that is how you tell create from
   * edit.
   */
  readonly id = input(undefined, {
    transform: (value: string | number | undefined) =>
      value === undefined ? undefined : numberAttribute(value),
  });

  // TODO(Kevin) 1. The form model. Build a FormGroup with one control per RideRequest field
  //   (core/models.ts). Mirror the API's rules (api/.../ride/RideRequest.java) with Validators:
  //   - date: required, not in the future. There's no built-in "not in the future" validator, so
  //     write a small ValidatorFn. Hint: shared/week.ts has today(), and "YYYY-MM-DD" strings
  //     compare correctly with < and >.
  //   - distanceKm: required, greater than 0 (Validators.min(0.01) is close enough), at most two
  //     decimals (Validators.pattern, or skip this one and let the API answer 400).
  //   - movingTimeMinutes: required, at least 1. elevationGainM: required, at least 0.
  //   - notes: optional, at most 1000 characters. bikeId: required.
  //   Hint: inject(FormBuilder).nonNullable.group({...}) gives you typed controls. C# analogy:
  //   the FormGroup is your view model, and the Validators are its data annotations.
  protected readonly form = inject(FormBuilder).nonNullable.group({
    date: [today(), [Validators.required, notInFuture]],
    distanceKm: [null as number | null, [Validators.required, Validators.min(0.01)]],
    movingTimeMinutes: [null as number | null, [Validators.required, Validators.min(1)]],
    elevationGainM: [null as number | null, [Validators.required, Validators.min(0)]],
    notes: ['', Validators.maxLength(1000)],
    bikeId: [null as number | null, Validators.required],
  })

  // TODO(Kevin) 2. Page state as signals, like RideDetail: the bikes for the dropdown, a loading
  //   flag, an error message, and a "saving" flag for the Save button.
  protected readonly bikes = signal<Bike[] | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly saving = signal(false);

  // TODO(Kevin) 3. ngOnInit: load the bikes for the dropdown. In edit mode also load the ride and
  //   copy its fields into the form (patchValue). Ride has extra fields (id, bikeName): does
  //   patchValue mind? Hint: in create mode, default the date to today.
  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    const id = this.id();

    if (id !== undefined) { // Check if in edit mode
      // Load rides
      this.rideService.get(id).subscribe({
        next: (ride) => {
          this.form.patchValue({ ...ride, notes: ride.notes ?? '' });
          this.loading.set(false);
        },
        error: (err: unknown) => {
          this.error.set(errorMessage(err));
          this.loading.set(false);
        },
      });
    }

    // Load bikes
    this.bikeService.list().subscribe({
      next: (bikes) => {
        this.bikes.set(bikes);
        if (id === undefined) {
          this.loading.set(false);
        }
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  // TODO(Kevin) 4. submit(): if the form is invalid, markAllAsTouched() so every error shows, and
  //   stop. Otherwise build a RideRequest from getRawValue() and call create() or update()
  //   depending on id(). On success, navigate to the ride's detail page (/rides/:id). On error,
  //   show errorMessage(err) from core/api-error.ts and let the user try again.
  //   Hint: what type does the <select> give you for bikeId? The test expects a number.
  //   Look up [ngValue] versus [value] on <option>.
  protected submit(): void {
    const id = this.id();
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const request = this.form.getRawValue() as RideRequest;
      const save$ = id === undefined ? this.rideService.create(request) : this.rideService.update(id, request);
      this.saving.set(true);
      save$.subscribe({
        next: (ride) => {
          this.router.navigate(['/rides', ride.id]);
        },
        error: (err: unknown) => {
          this.error.set(errorMessage(err));
          this.saving.set(false);
        }
      });
  }

  // TODO(Kevin) 5. A small helper the template can call, such as showError('distanceKm'), so the
  //   template doesn't repeat "control.invalid && (control.touched || submitted)" six times.
  protected showError(field: keyof typeof this.form.controls): boolean {
    return this.form.controls[field].invalid && this.form.controls[field].touched;
  }
}