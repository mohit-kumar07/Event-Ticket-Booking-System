import { useState, type FormEvent } from "react";
import { bookEventTickets } from "../api/eventsApi";
import { ApiError } from "../api/client";
import type { EventItem } from "../types";
import { formatCurrency, formatEventDate } from "./EventCard";

const MAX_TICKETS_PER_BOOKING = 5;

interface BookModalProps {
  event: EventItem;
  onClose: () => void;
  onBooked: (eventName: string, tickets: number) => void;
}

export function BookModal({ event, onClose, onBooked }: BookModalProps) {
  const [tickets, setTickets] = useState<string>("1");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const maxAllowed = Math.min(MAX_TICKETS_PER_BOOKING, event.seatsAvailable);
  const parsedTickets = Number(tickets);
  const isValidCount =
    Number.isInteger(parsedTickets) &&
    parsedTickets >= 1 &&
    parsedTickets <= maxAllowed;

  const estimatedTotal = isValidCount ? parsedTickets * event.price : 0;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!isValidCount) {
      setError(`Choose a whole number between 1 and ${maxAllowed}.`);
      return;
    }

    setSubmitting(true);
    setError(null);
    try {
      await bookEventTickets(event.id, parsedTickets);
      onBooked(event.name, parsedTickets);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to complete booking");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="book-modal-title"
    >
      <div className="bg-white rounded-2xl shadow-xl max-w-md w-full p-6 space-y-5">
        <div className="flex items-start justify-between gap-4">
          <div>
            <h2 id="book-modal-title" className="text-xl font-bold text-slate-900">
              Book Tickets
            </h2>
            <p className="text-sm text-slate-600 mt-1">
              {event.name} · {event.venue}
            </p>
            <p className="text-xs text-slate-500 mt-0.5">{formatEventDate(event.dateTime)}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close booking dialog"
            className="text-slate-400 hover:text-slate-700 text-lg leading-none"
          >
            ✕
          </button>
        </div>

        <form onSubmit={handleSubmit} noValidate className="space-y-4">
          <div>
            <label htmlFor="ticket-count" className="block text-sm font-medium text-slate-700 mb-1">
              Number of tickets (max {maxAllowed})
            </label>
            <input
              id="ticket-count"
              type="number"
              min={1}
              max={maxAllowed}
              step={1}
              value={tickets}
              onChange={(e) => setTickets(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
              required
            />
          </div>

          <div className="rounded-xl bg-slate-50 border border-slate-200 p-3.5 flex items-center justify-between text-sm">
            <span className="text-slate-600">
              Total ({isValidCount ? parsedTickets : 0} × {formatCurrency(event.price)})
            </span>
            <span className="text-base font-bold text-slate-900">
              {formatCurrency(estimatedTotal)}
            </span>
          </div>

          {error && (
            <div className="rounded-xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-sm text-rose-700">
              {error}
            </div>
          )}

          <div className="flex items-center justify-end gap-3 pt-1">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-xl border border-slate-300 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="px-5 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold hover:bg-indigo-700 disabled:opacity-60"
            >
              {submitting ? "Booking..." : "Confirm Booking"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
