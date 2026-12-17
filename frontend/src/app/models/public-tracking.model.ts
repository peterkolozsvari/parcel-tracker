import { ShipmentStatus } from './shipment.model';

export interface PublicTrackingEvent {
  status: ShipmentStatus;
  occurredAt: string;
}
export interface PublicTracking {
  trackingNumber: string;
  status: ShipmentStatus;
  events: PublicTrackingEvent[];
}
export function normalizeTrackingNumber(value: string): string {
  return value.trim().toUpperCase();
}
export function isValidTrackingNumber(value: string): boolean {
  return /^[A-HJ-NP-Z1-9]{10}$/.test(normalizeTrackingNumber(value));
}
