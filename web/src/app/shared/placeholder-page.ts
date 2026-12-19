import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

/**
 * Stands in for pages that later milestones build: the ride form (milestone 5, hand-written by
 * Kevin) and the stats page (milestone 5). The route passes `heading` and `milestone` as data.
 */
@Component({
  selector: 'app-placeholder-page',
  imports: [RouterLink],
  template: `
    <h2>{{ heading() }}</h2>
    <p>This page arrives in milestone {{ milestone() }}.</p>
    <a routerLink="/rides">Back to rides</a>
  `,
})
export class PlaceholderPage {
  readonly heading = input.required<string>();
  readonly milestone = input.required<number>();
}
