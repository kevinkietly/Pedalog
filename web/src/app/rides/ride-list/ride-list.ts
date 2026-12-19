import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { errorMessage } from '../../core/api-error';
import { Ride } from '../../core/models';
import { RideService } from '../../core/ride.service';
import { formatMinutes } from '../../shared/format';

export type SortDirection = 'desc' | 'asc';

/** /rides: every ride, newest first by default, with a toggle to sort by date either way. */
@Component({
  selector: 'app-ride-list',
  imports: [RouterLink, DatePipe, DecimalPipe],
  templateUrl: './ride-list.html',
  styleUrl: './ride-list.css',
})
export class RideList implements OnInit {
  private readonly rideService = inject(RideService);

  protected readonly rides = signal<Ride[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly sortDirection = signal<SortDirection>('desc');

  /** The rides in the chosen order. ISO dates sort correctly as strings; ties fall back to id. */
  protected readonly sortedRides = computed(() => {
    const sign = this.sortDirection() === 'desc' ? -1 : 1;
    return [...this.rides()].sort((a, b) => sign * (a.date.localeCompare(b.date) || a.id - b.id));
  });

  protected readonly formatMinutes = formatMinutes;

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.rideService.list().subscribe({
      next: (rides) => {
        this.rides.set(rides);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected toggleSort(): void {
    this.sortDirection.update((direction) => (direction === 'desc' ? 'asc' : 'desc'));
  }
}
