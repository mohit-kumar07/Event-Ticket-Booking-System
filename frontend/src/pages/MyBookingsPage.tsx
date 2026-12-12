import { useCallback, useEffect, useState } from "react";
import { cancelBooking, getMyBookings } from "../api/bookingsApi";
import { ApiError } from "../api/client";
import { formatCurrency, formatEventDate } from "../components/EventCard";
import { useToast } from "../context/ToastContext";
import type { BookingItem } from "../types";

function canCancelBooking(booking: BookingItem): boolean {
  return (
    booking.status === "CONFIRMED" &&
    new Date(booking.eventDateTime).getTime() > Date.now()
  );
}

export function MyBookingsPage() {
  const { showToast } = useToast();
  const [bookings, setBookings] = useState<BookingItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [cancellingId, setCancellingId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadBookings = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await getMyBookings();
      setBookings(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to load your bookings");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadBookings();
  }, [loadBookings]);

  const handleCancel = async (booking: BookingItem) => {
    setCancellingId(booking.id);
    try {
      const updated = await cancelBooking(booking.id);
      setBookings((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
      showToast(`Cancelled booking for ${booking.eventName}.`);
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "Unable to cancel booking",
        "error"
      );
    } finally {
      setCancellingId(null);
    }
  };

  return (
    <main className="max-w-5xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">My Bookings</h1>
        <p className="text-sm text-slate-600">
          View your ticket reservations and cancel eligible upcoming bookings.
        </p>
      </div>

      {error && (
        <div className="rounded-2xl bg-rose-50 border border-rose-200 p-4 flex items-center justify-between gap-4">
          <p className="text-sm text-rose-800">{error}</p>
          <button
            type="button"
            onClick={() => void loadBookings()}
            className="px-3 py-1.5 rounded-lg bg-rose-600 text-white text-xs font-semibold hover:bg-rose-700"
          >
            Retry
          </button>
        </div>
      )}

      {loading ? (
        <div className="space-y-4" aria-label="Loading bookings">
          {[1, 2].map((item) => (
            <div key={item} className="h-28 rounded-2xl bg-white border border-slate-200 animate-pulse" />
          ))}
        </div>
      ) : bookings.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center space-y-2">
          <p className="text-base font-semibold text-slate-800">No bookings yet</p>
          <p className="text-sm text-slate-500">
            Explore upcoming events on the dashboard to reserve your tickets.
          </p>
        </div>
      ) : (
        <div className="space-y-4">
          {bookings.map((booking) => {
            const cancellable = canCancelBooking(booking);
            return (
              <article
                key={booking.id}
                className="bg-white rounded-2xl border border-slate-200 shadow-sm p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
              >
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className={`px-2.5 py-0.5 rounded-full text-xs font-semibold ${
                        booking.status === "CONFIRMED"
                          ? "bg-emerald-100 text-emerald-800"
                          : "bg-slate-200 text-slate-700"
                      }`}
                    >
                      {booking.status}
                    </span>
                    <span className="text-xs font-mono text-slate-500 bg-slate-100 px-2 py-0.5 rounded">
                      {booking.eventCode}
                    </span>
                    <span className="text-xs text-slate-500 capitalize">
                      {booking.eventCategory}
                    </span>
                  </div>

                  <h2 className="text-lg font-bold text-slate-900">{booking.eventName}</h2>
                  <p className="text-sm text-slate-600">
                    {booking.eventVenue} · {formatEventDate(booking.eventDateTime)}
                  </p>
                  <p className="text-xs text-slate-500">
                    Booked on {formatEventDate(booking.bookedAt)}
                  </p>
                </div>

                <div className="flex sm:flex-col items-center sm:items-end justify-between gap-3 border-t sm:border-t-0 pt-3 sm:pt-0 border-slate-100">
                  <div className="text-left sm:text-right">
                    <p className="text-xs text-slate-500">
                      {booking.tickets} ticket{booking.tickets > 1 ? "s" : ""} ×{" "}
                      {formatCurrency(booking.unitPrice)}
                    </p>
                    <p className="text-lg font-bold text-slate-900">
                      {formatCurrency(booking.totalPrice)}
                    </p>
                  </div>

                  {cancellable && (
                    <button
                      type="button"
                      disabled={cancellingId === booking.id}
                      onClick={() => void handleCancel(booking)}
                      className="px-4 py-2 rounded-xl border border-rose-300 text-rose-700 text-sm font-semibold hover:bg-rose-50 disabled:opacity-60 transition-colors"
                    >
                      {cancellingId === booking.id ? "Cancelling..." : "Cancel"}
                    </button>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}
    </main>
  );
}
