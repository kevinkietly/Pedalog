import { Component, inject, input, numberAttribute, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { BikeService } from '../../core/bike.service';
import { RideService } from '../../core/ride.service';
import { today } from '../../shared/week';
import { Bike, RideRequest } from '../../core/models';
import { errorMessage } from '../../core/api-error';

const notInFuture: ValidatorFn = (control) => (control.value > today() ? { future: true } : null);

/**
 * /rides/new and /rides/:id/edit: one reactive form for both.
 */
@Component({
  selector: 'app-ride-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './ride-form.html',
  styleUrl: './ride-form.css',
})
export class RideForm implements OnInit {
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

  protected readonly form = inject(FormBuilder).nonNullable.group({
    date: [today(), [Validators.required, notInFuture]],
    distanceKm: [null as number | null, [Validators.required, Validators.min(0.01)]],
    movingTimeMinutes: [null as number | null, [Validators.required, Validators.min(1)]],
    elevationGainM: [null as number | null, [Validators.required, Validators.min(0)]],
    notes: ['', Validators.maxLength(1000)],
    bikeId: [null as number | null, Validators.required],
  });

  protected readonly bikes = signal<Bike[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly saving = signal(false);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    const id = this.id();

    if (id !== undefined) {
      // Check if in edit mode
      // Load the ride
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

  protected submit(): void {
    const id = this.id();
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const request = this.form.getRawValue() as RideRequest;
    const save$ =
      id === undefined ? this.rideService.create(request) : this.rideService.update(id, request);
    this.saving.set(true);
    save$.subscribe({
      next: (ride) => {
        this.router.navigate(['/rides', ride.id]);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.saving.set(false);
      },
    });
  }

  protected showError(field: keyof typeof this.form.controls): boolean {
    return this.form.controls[field].invalid && this.form.controls[field].touched;
  }
}
