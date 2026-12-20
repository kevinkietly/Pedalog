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
