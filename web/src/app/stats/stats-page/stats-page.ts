import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { errorMessage } from '../../core/api-error';
import { WeeklyStats } from '../../core/models';
import { StatsService } from '../../core/stats.service';
import { formatMinutes } from '../../shared/format';
import { addDays, mondayOf, today } from '../../shared/week';
import { WeekSummaryCard } from '../week-summary/week-summary';

/**
 * /stats: one week's totals. The week picker always sends a Monday (spec 9.2): the arrows move a
 * week at a time and any date picked in the date box snaps to the Monday of its week.
 */
@Component({
  selector: 'app-stats-page',
  imports: [RouterLink, DatePipe, DecimalPipe, WeekSummaryCard],
  templateUrl: './stats-page.html',
  styleUrl: './stats-page.css',
})
export class StatsPage implements OnInit, OnDestroy {
  private readonly statsService = inject(StatsService);
  private request?: Subscription;

  protected readonly weekStart = signal(mondayOf(today()));
  protected readonly weekEnd = computed(() => addDays(this.weekStart(), 6));
  /** Future weeks hold no rides (ride dates can't be in the future), so stop at this week. */
  protected readonly isCurrentWeek = computed(() => this.weekStart() >= mondayOf(today()));

  protected readonly stats = signal<WeeklyStats | null>(null);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  /** The longest bar is the first bike's, since the API sorts longest first. */
  protected readonly maxBikeDistance = computed(
    () => this.stats()?.distanceByBike[0]?.distanceKm ?? 0,
  );

  protected readonly formatMinutes = formatMinutes;
  protected readonly today = today;

  ngOnInit(): void {
    this.load();
  }

  ngOnDestroy(): void {
    this.request?.unsubscribe();
  }

  protected previousWeek(): void {
    this.showWeek(addDays(this.weekStart(), -7));
  }

  protected nextWeek(): void {
    this.showWeek(addDays(this.weekStart(), 7));
  }

  /** The date box's change event: an empty value (cleared box) is ignored. */
  protected pickDate(value: string): void {
    if (value) {
      this.showWeek(mondayOf(value));
    }
  }

  protected load(): void {
    // Cancel a request still in flight, so a slow answer for an old week can't overwrite this one.
    this.request?.unsubscribe();
    this.loading.set(true);
    this.error.set(null);
    this.request = this.statsService.weekly(this.weekStart()).subscribe({
      next: (stats) => {
        this.stats.set(stats);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected barWidth(distanceKm: number): string {
    const max = this.maxBikeDistance();
    return max > 0 ? `${(distanceKm / max) * 100}%` : '0%';
  }

  private showWeek(weekStart: string): void {
    if (weekStart !== this.weekStart()) {
      this.weekStart.set(weekStart);
      this.load();
    }
  }
}
