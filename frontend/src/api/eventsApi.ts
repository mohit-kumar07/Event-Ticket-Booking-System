import { apiRequest } from "./client";
import type { BookingItem, EventFormPayload, EventItem, SearchFilters } from "../types";

export function listUpcomingEvents(): Promise<EventItem[]> {
  return apiRequest<EventItem[]>("/events");
}

export function searchEvents(filters: Partial<SearchFilters>): Promise<EventItem[]> {
  const params = new URLSearchParams();
  if (filters.name?.trim()) params.set("name", filters.name.trim());
  if (filters.venue?.trim()) params.set("venue", filters.venue.trim());
  if (filters.category?.trim()) params.set("category", filters.category.trim());
  if (filters.dateFrom?.trim()) params.set("dateFrom", filters.dateFrom.trim());
  if (filters.dateTo?.trim()) params.set("dateTo", filters.dateTo.trim());
  if (filters.minPrice?.trim()) params.set("minPrice", filters.minPrice.trim());
  if (filters.maxPrice?.trim()) params.set("maxPrice", filters.maxPrice.trim());

  const query = params.toString();
  return apiRequest<EventItem[]>(query ? `/events/search?${query}` : "/events/search");
}

export function createEvent(payload: EventFormPayload): Promise<EventItem> {
  return apiRequest<EventItem>("/events", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function updateEvent(id: number, payload: EventFormPayload): Promise<EventItem> {
  return apiRequest<EventItem>(`/events/${id}`, {
    method: "PUT",
    body: JSON.stringify(payload),
  });
}

export function deleteEvent(id: number): Promise<void> {
  return apiRequest<void>(`/events/${id}`, {
    method: "DELETE",
  });
}

export function addEventSeats(id: number, seats: number): Promise<EventItem> {
  return apiRequest<EventItem>(`/events/${id}/add-seats`, {
    method: "POST",
    body: JSON.stringify({ seats }),
  });
}

export function bookEventTickets(id: number, tickets: number): Promise<BookingItem> {
  return apiRequest<BookingItem>(`/events/${id}/book`, {
    method: "POST",
    body: JSON.stringify({ tickets }),
  });
}
