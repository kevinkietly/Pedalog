import { Routes } from '@angular/router';
import { RideDetail } from './rides/ride-detail/ride-detail';
import { RideForm } from './rides/ride-form/ride-form';
import { RideList } from './rides/ride-list/ride-list';
import { StatsPage } from './stats/stats-page/stats-page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'rides' },
  { path: 'rides', component: RideList, title: 'Rides · Pedalog' },
  // 'rides/new' must come before 'rides/:id', or the router would read "new" as an id.
  { path: 'rides/new', component: RideForm, title: 'New ride · Pedalog' },
  { path: 'rides/:id', component: RideDetail, title: 'Ride · Pedalog' },
  { path: 'rides/:id/edit', component: RideForm, title: 'Edit ride · Pedalog' },
  { path: 'stats', component: StatsPage, title: 'Weekly stats · Pedalog' },
  { path: '**', redirectTo: 'rides' },
];
