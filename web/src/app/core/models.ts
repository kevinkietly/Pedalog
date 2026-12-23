/**
 * Typed models matching the API's DTOs (api/src/main/java/com/pedalog/api).
 * Dates arrive as ISO strings (YYYY-MM-DD); BigDecimal fields arrive as JSON numbers.
 */

export type BikeType = 'ROAD' | 'GRAVEL' | 'MOUNTAIN' | 'COMMUTER' | 'OTHER';

/** BikeResponse */
export interface Bike {
  id: number;
  name: string;
  type: BikeType;
  notes: string | null;
}

/** BikeRequest: body of POST and PUT /api/bikes */
export interface BikeRequest {
  name: string;
  type: BikeType;
  notes?: string | null;
}

/** RideResponse */
export interface Ride {
  id: number;
  date: string;
  distanceKm: number;
  movingTimeMinutes: number;
  elevationGainM: number;
  notes: string | null;
  bikeId: number;
  bikeName: string;
}

/** RideRequest: body of POST and PUT /api/rides */
export interface RideRequest {
  date: string;
  distanceKm: number;
  movingTimeMinutes: number;
  elevationGainM: number;
  notes?: string | null;
  bikeId: number;
}

/** WeeklyStatsResponse.LongestRide */
export interface LongestRide {
  id: number;
  date: string;
  distanceKm: number;
}

/** WeeklyStatsResponse.BikeDistance */
export interface BikeDistance {
  bikeId: number;
  bikeName: string;
  distanceKm: number;
}

/**
 * WeeklyStatsResponse: totals for the seven days from weekStart to weekEnd, both included.
 * An empty week has zero totals, no bikes and a null longestRide.
 */
export interface WeeklyStats {
  weekStart: string;
  weekEnd: string;
  totalDistanceKm: number;
  totalMovingTimeMinutes: number;
  totalElevationM: number;
  rideCount: number;
  longestRide: LongestRide | null;
  /** Longest distance first. */
  distanceByBike: BikeDistance[];
}

/** WeekSummaryResponse: a short text about the week, written by Claude and never stored. */
export interface WeekSummary {
  weekStart: string;
  weekEnd: string;
  summary: string;
}
