import { Routes } from '@angular/router';
import { RideDetail } from './rides/ride-detail/ride-detail';
import { RideList } from './rides/ride-list/ride-list';
import { PlaceholderPage } from './shared/placeholder-page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'rides' },
  { path: 'rides', component: RideList, title: 'Rides · Pedalog' },
  // 'rides/new' must come before 'rides/:id', or the router would read "new" as an id.
  {
    path: 'rides/new',
    component: PlaceholderPage,
    title: 'New ride · Pedalog',
    data: { heading: 'New ride', milestone: 5 },
  },
  { path: 'rides/:id', component: RideDetail, title: 'Ride · Pedalog' },
  {
    path: 'rides/:id/edit',
    component: PlaceholderPage,
    title: 'Edit ride · Pedalog',
    data: { heading: 'Edit ride', milestone: 5 },
  },
  {
    path: 'stats',
    component: PlaceholderPage,
    title: 'Weekly stats · Pedalog',
    data: { heading: 'Weekly stats', milestone: 5 },
  },
  { path: '**', redirectTo: 'rides' },
];
