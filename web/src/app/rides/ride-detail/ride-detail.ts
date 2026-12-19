import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, input, numberAttribute, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api-error';
import { Ride } from '../../core/models';
import { RideService } from '../../core/ride.service';
import { formatMinutes } from '../../shared/format';

/** /rides/:id: one ride. The router passes ":id" to the `id` input (withComponentInputBinding). */
@Component({
  selector: 'app-ride-detail',
  imports: [RouterLink, DatePipe, DecimalPipe],
  templateUrl: './ride-detail.html',
  styleUrl: './ride-detail.css',
})
export class RideDetail implements OnInit {
  private readonly rideService = inject(RideService);

  readonly id = input.required({ transform: numberAttribute });

  protected readonly ride = signal<Ride | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly notFound = signal(false);

  protected readonly formatMinutes = formatMinutes;

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.notFound.set(false);

    if (!Number.isInteger(this.id()) || this.id() <= 0) {
      this.notFound.set(true);
      this.loading.set(false);
      return;
    }

    this.rideService.get(this.id()).subscribe({
      next: (ride) => {
        this.ride.set(ride);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        if (err instanceof HttpErrorResponse && err.status === 404) {
          this.notFound.set(true);
        } else {
          this.error.set(errorMessage(err));
        }
        this.loading.set(false);
      },
    });
  }
}
