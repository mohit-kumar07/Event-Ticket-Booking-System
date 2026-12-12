import { useCallback, useEffect, useState } from "react";
import { ApiError } from "../api/client";
import { listUpcomingEvents, searchEvents } from "../api/eventsApi";
import { BookModal } from "../components/BookModal";
import { EventCard } from "../components/EventCard";
import { SearchBar } from "../components/SearchBar";
import { useToast } from "../context/ToastContext";
import type { EventItem, SearchFilters } from "../types";

const EMPTY_FILTERS: SearchFilters = {
  name: "",
  venue: "",
  category: "",
  dateFrom: "",
  dateTo: "",
  minPrice: "",
  maxPrice: "",
};

function hasActiveFilters(filters: SearchFilters): boolean {
  return Object.values(filters).some((value) => value.trim().length > 0);
}

export function DashboardPage() {
  const { showToast } = useToast();
  const [events, setEvents] = useState<EventItem[]>([]);
  const [filters, setFilters] = useState<SearchFilters>(EMPTY_FILTERS);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedEvent, setSelectedEvent] = useState<EventItem | null>(null);

  const loadEvents = useCallback(async (activeFilters: SearchFilters) => {
    setLoading(true);
    setError(null);
    try {
      const data = hasActiveFilters(activeFilters)
        ? await searchEvents(activeFilters)
        : await listUpcomingEvents();
      setEvents(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to load events");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadEvents(EMPTY_FILTERS);
  }, [loadEvents]);

  const handleSearch = () => {
    void loadEvents(filters);
  };

  const handleReset = () => {
    setFilters(EMPTY_FILTERS);
    void loadEvents(EMPTY_FILTERS);
  };

  const handleBooked = async (eventName: string, tickets: number) => {
    setSelectedEvent(null);
    showToast(`Booked ${tickets} ticket${tickets > 1 ? "s" : ""} for ${eventName}!`);
    await loadEvents(filters);
  };

  return (
    <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Upcoming Events</h1>
          <p className="text-sm text-slate-600">
            Browse live events, filter by category or price, and reserve your seats instantly.
          </p>
        </div>
      </div>

      <SearchBar
        filters={filters}
        onChange={setFilters}
        onSearch={handleSearch}
        onReset={handleReset}
        loading={loading}
      />

      {error && (
        <div className="rounded-2xl bg-rose-50 border border-rose-200 p-4 flex items-center justify-between gap-4">
          <p className="text-sm text-rose-800">{error}</p>
          <button
            type="button"
            onClick={() => void loadEvents(filters)}
            className="px-3 py-1.5 rounded-lg bg-rose-600 text-white text-xs font-semibold hover:bg-rose-700"
          >
            Retry
          </button>
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5" aria-label="Loading events">
          {[1, 2, 3].map((item) => (
            <div
              key={item}
              className="h-64 rounded-2xl bg-white border border-slate-200 p-5 animate-pulse space-y-4"
            >
              <div className="h-5 w-24 bg-slate-200 rounded-full" />
              <div className="h-6 w-3/4 bg-slate-200 rounded" />
              <div className="h-4 w-1/2 bg-slate-200 rounded" />
              <div className="h-10 w-full bg-slate-200 rounded-xl mt-8" />
            </div>
          ))}
        </div>
      ) : events.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center space-y-2">
          <p className="text-base font-semibold text-slate-800">No events found</p>
          <p className="text-sm text-slate-500">
            Try adjusting your search criteria or check back later for new listings.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {events.map((event) => (
            <EventCard key={event.id} event={event} onBookClick={setSelectedEvent} />
          ))}
        </div>
      )}

      {selectedEvent && (
        <BookModal
          event={selectedEvent}
          onClose={() => setSelectedEvent(null)}
          onBooked={handleBooked}
        />
      )}
    </main>
  );
}
