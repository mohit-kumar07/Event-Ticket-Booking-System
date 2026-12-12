import { apiRequest } from "./client";
import type { BookingItem } from "../types";

export function getMyBookings(): Promise<BookingItem[]> {
  return apiRequest<BookingItem[]>("/bookings/me");
}

export function cancelBooking(bookingId: number): Promise<BookingItem> {
  return apiRequest<BookingItem>(`/bookings/${bookingId}/cancel`, {
    method: "POST",
  });
}
