export type Role = "USER" | "ADMIN";

export type EventCategory = "concert" | "conference" | "sports" | "theatre";

export type BookingStatus = "CONFIRMED" | "CANCELLED";

export interface User {
  id: number;
  name: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface EventItem {
  id: number;
  code: string;
  name: string;
  venue: string;
  category: EventCategory;
  dateTime: string;
  price: number;
  seatsAvailable: number;
}

export interface EventFormPayload {
  code: string;
  name: string;
  venue: string;
  category: EventCategory;
  dateTime: string;
  price: number;
  seatsAvailable: number;
}

export interface BookingItem {
  id: number;
  eventId: number;
  eventCode: string;
  eventName: string;
  eventVenue: string;
  eventCategory: EventCategory;
  eventDateTime: string;
  unitPrice: number;
  tickets: number;
  totalPrice: number;
  bookedAt: string;
  status: BookingStatus;
}

export interface SearchFilters {
  name: string;
  venue: string;
  category: string;
  dateFrom: string;
  dateTo: string;
  minPrice: string;
  maxPrice: string;
}

export interface ApiErrorBody {
  status: number;
  error: string;
  message: string;
  timestamp: string;
  fieldErrors?: Record<string, string>;
}
