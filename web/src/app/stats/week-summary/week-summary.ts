import { Component, OnDestroy, effect, inject, input, signal } from '@angular/core';
import { Subscription } from 'rxjs';
import { errorMessage } from '../../core/api-error';
import { StatsService } from '../../core/stats.service';

/**
 * "Summarize my week" on the stats page. Nothing is sent until the button is clicked, because each
 * summary is a paid call to the Claude API.
 */
@Component({
  selector: 'app-week-summary',
  templateUrl: './week-summary.html',
  styleUrl: './week-summary.css',
})
export class WeekSummaryCard implements OnDestroy {
  private readonly statsService = inject(StatsService);
  private request?: Subscription;

  /** The Monday of the week to summarize. */
  readonly weekStart = input.required<string>();

  protected readonly summary = signal<string | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  constructor() {
    // A summary belongs to one week, so start over when the week changes.
    effect(() => {
      this.weekStart();
      this.reset();
    });
  }

  ngOnDestroy(): void {
    this.request?.unsubscribe();
  }

  protected summarize(): void {
    this.reset();
    this.loading.set(true);
    this.request = this.statsService.summarize(this.weekStart()).subscribe({
      next: ({ summary }) => {
        this.summary.set(summary);
        this.loading.set(false);
      },
      error: (err: unknown) => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      },
    });
  }

  private reset(): void {
    this.request?.unsubscribe();
    this.summary.set(null);
    this.error.set(null);
    this.loading.set(false);
  }
}
