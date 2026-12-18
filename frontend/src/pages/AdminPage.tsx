import { useCallback, useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../api/client";
import {
  addEventSeats,
  createEvent,
  deleteEvent,
  searchEvents,
  updateEvent,
} from "../api/eventsApi";
import { formatCurrency, formatEventDate } from "../components/EventCard";
import { useToast } from "../context/ToastContext";
import type { EventCategory, EventFormPayload, EventItem } from "../types";

const MAX_SEATS_TO_ADD = 5;

interface EventFormState {
  code: string;
  name: string;
  venue: string;
  category: EventCategory;
  dateTime: string;
  price: string;
  seatsAvailable: string;
}

const INITIAL_FORM: EventFormState = {
  code: "",
  name: "",
  venue: "",
  category: "concert",
  dateTime: "",
  price: "",
  seatsAvailable: "",
};

function toDateTimeLocalValue(iso: string): string {
  return iso.length >= 16 ? iso.slice(0, 16) : iso;
}

export function AdminPage() {
  const { showToast } = useToast();
  const [events, setEvents] = useState<EventItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [editingId, setEditingId] = useState<number | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [form, setForm] = useState<EventFormState>(INITIAL_FORM);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [seatsTarget, setSeatsTarget] = useState<EventItem | null>(null);
  const [seatsToAdd, setSeatsToAdd] = useState("5");
  const [addingSeats, setAddingSeats] = useState(false);

  const loadAllEvents = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await searchEvents({});
      setEvents(data);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "Failed to load events");
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAllEvents();
  }, [loadAllEvents]);

  const openCreateForm = () => {
    setEditingId(null);
    setForm(INITIAL_FORM);
    setFormError(null);
    setFormOpen(true);
  };

  const openEditForm = (event: EventItem) => {
    setEditingId(event.id);
    setForm({
      code: event.code,
      name: event.name,
      venue: event.venue,
      category: event.category,
      dateTime: toDateTimeLocalValue(event.dateTime),
      price: String(event.price),
      seatsAvailable: String(event.seatsAvailable),
    });
    setFormError(null);
    setFormOpen(true);
  };

  const handleSaveEvent = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setFormError(null);

    const payload: EventFormPayload = {
      code: form.code.trim(),
      name: form.name.trim(),
      venue: form.venue.trim(),
      category: form.category,
      dateTime: form.dateTime.length === 16 ? `${form.dateTime}:00` : form.dateTime,
      price: Number(form.price),
      seatsAvailable: Number(form.seatsAvailable),
    };

    try {
      if (editingId !== null) {
        await updateEvent(editingId, payload);
        showToast(`Updated event ${payload.code}.`);
      } else {
        await createEvent(payload);
        showToast(`Created event ${payload.code}.`);
      }
      setFormOpen(false);
      await loadAllEvents();
    } catch (err) {
      setFormError(err instanceof ApiError ? err.message : "Failed to save event");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (event: EventItem) => {
    try {
      await deleteEvent(event.id);
      setEvents((prev) => prev.filter((item) => item.id !== event.id));
      showToast(`Deleted event ${event.code}.`);
    } catch (err) {
      showToast(err instanceof ApiError ? err.message : "Failed to delete event", "error");
    }
  };

  const handleAddSeatsSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!seatsTarget) return;

    const count = Number(seatsToAdd);
    if (!Number.isInteger(count) || count < 1 || count > MAX_SEATS_TO_ADD) {
      showToast(`Seats must be a whole number between 1 and ${MAX_SEATS_TO_ADD}`, "error");
      return;
    }

    setAddingSeats(true);
    try {
      const updated = await addEventSeats(seatsTarget.id, count);
      setEvents((prev) => prev.map((item) => (item.id === updated.id ? updated : item)));
      showToast(`Added ${count} seats to ${updated.name}.`);
      setSeatsTarget(null);
    } catch (err) {
      showToast(err instanceof ApiError ? err.message : "Failed to add seats", "error");
    } finally {
      setAddingSeats(false);
    }
  };

  return (
    <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Admin Event Management</h1>
          <p className="text-sm text-slate-600">
            Create new events, update details, add seats, or remove unbooked events.
          </p>
        </div>
        <button
          type="button"
          onClick={openCreateForm}
          className="px-4 py-2.5 rounded-xl bg-indigo-600 text-white text-sm font-semibold hover:bg-indigo-700 self-start sm:self-auto"
        >
          + Add Event
        </button>
      </div>

      {formOpen && (
        <section className="bg-white rounded-2xl border border-slate-200 shadow-sm p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-bold text-slate-900">
              {editingId !== null ? "Update Event" : "Create Event"}
            </h2>
            <button
              type="button"
              onClick={() => setFormOpen(false)}
              className="text-sm text-slate-500 hover:text-slate-800"
            >
              Close
            </button>
          </div>

          <form onSubmit={handleSaveEvent} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            <div>
              <label htmlFor="admin-code" className="block text-xs font-medium text-slate-600 mb-1">
                Event code
              </label>
              <input
                id="admin-code"
                type="text"
                required
                value={form.code}
                onChange={(e) => setForm({ ...form, code: e.target.value })}
                placeholder="EVT-101"
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div>
              <label htmlFor="admin-name" className="block text-xs font-medium text-slate-600 mb-1">
                Name
              </label>
              <input
                id="admin-name"
                type="text"
                required
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                placeholder="Summer Jazz Festival"
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div>
              <label htmlFor="admin-venue" className="block text-xs font-medium text-slate-600 mb-1">
                Venue
              </label>
              <input
                id="admin-venue"
                type="text"
                required
                value={form.venue}
                onChange={(e) => setForm({ ...form, venue: e.target.value })}
                placeholder="Symphony Hall"
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div>
              <label htmlFor="admin-category" className="block text-xs font-medium text-slate-600 mb-1">
                Category
              </label>
              <select
                id="admin-category"
                value={form.category}
                onChange={(e) => setForm({ ...form, category: e.target.value as EventCategory })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                <option value="concert">Concert</option>
                <option value="conference">Conference</option>
                <option value="sports">Sports</option>
                <option value="theatre">Theatre</option>
              </select>
            </div>

            <div>
              <label htmlFor="admin-datetime" className="block text-xs font-medium text-slate-600 mb-1">
                Date &amp; time
              </label>
              <input
                id="admin-datetime"
                type="datetime-local"
                required
                value={form.dateTime}
                onChange={(e) => setForm({ ...form, dateTime: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label htmlFor="admin-price" className="block text-xs font-medium text-slate-600 mb-1">
                  Price ($)
                </label>
                <input
                  id="admin-price"
                  type="number"
                  min={0}
                  step="0.01"
                  required
                  value={form.price}
                  onChange={(e) => setForm({ ...form, price: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label htmlFor="admin-seats" className="block text-xs font-medium text-slate-600 mb-1">
                  Seats
                </label>
                <input
                  id="admin-seats"
                  type="number"
                  min={0}
                  step={1}
                  required
                  value={form.seatsAvailable}
                  onChange={(e) => setForm({ ...form, seatsAvailable: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            {formError && (
              <div className="sm:col-span-2 lg:col-span-3 rounded-xl bg-rose-50 border border-rose-200 px-3.5 py-2 text-sm text-rose-700">
                {formError}
              </div>
            )}

            <div className="sm:col-span-2 lg:col-span-3 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setFormOpen(false)}
                className="px-4 py-2 rounded-xl border border-slate-300 text-sm font-medium text-slate-700"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={saving}
                className="px-5 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold hover:bg-indigo-700 disabled:opacity-60"
              >
                {saving ? "Saving..." : editingId !== null ? "Save Changes" : "Create Event"}
              </button>
            </div>
          </form>
        </section>
      )}

      {error && (
        <div className="rounded-2xl bg-rose-50 border border-rose-200 p-4 text-sm text-rose-800">
          {error}
        </div>
      )}

      {loading ? (
        <div className="h-48 rounded-2xl bg-white border border-slate-200 animate-pulse" />
      ) : events.length === 0 ? (
        <div className="bg-white rounded-2xl border border-slate-200 p-10 text-center text-sm text-slate-500">
          No events yet. Click &ldquo;+ Add Event&rdquo; to create your first event.
        </div>
      ) : (
        <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wider text-slate-500">
              <tr>
                <th className="px-4 py-3">Code</th>
                <th className="px-4 py-3">Event</th>
                <th className="px-4 py-3">Category</th>
                <th className="px-4 py-3">Date &amp; Time</th>
                <th className="px-4 py-3">Price</th>
                <th className="px-4 py-3">Seats</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {events.map((event) => (
                <tr key={event.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-mono text-xs text-slate-600">{event.code}</td>
                  <td className="px-4 py-3">
                    <div className="font-semibold text-slate-900">{event.name}</div>
                    <div className="text-xs text-slate-500">{event.venue}</div>
                  </td>
                  <td className="px-4 py-3 capitalize text-slate-700">{event.category}</td>
                  <td className="px-4 py-3 text-slate-600">{formatEventDate(event.dateTime)}</td>
                  <td className="px-4 py-3 font-medium text-slate-900">
                    {formatCurrency(event.price)}
                  </td>
                  <td className="px-4 py-3 font-semibold text-slate-900">{event.seatsAvailable}</td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          setSeatsTarget(event);
                          setSeatsToAdd("5");
                        }}
                        className="px-2.5 py-1 rounded-lg bg-emerald-50 text-emerald-700 hover:bg-emerald-100 text-xs font-semibold"
                      >
                        Add Seats
                      </button>
                      <button
                        type="button"
                        onClick={() => openEditForm(event)}
                        className="px-2.5 py-1 rounded-lg bg-slate-100 text-slate-700 hover:bg-slate-200 text-xs font-semibold"
                      >
                        Edit
                      </button>
                      <button
                        type="button"
                        onClick={() => void handleDelete(event)}
                        className="px-2.5 py-1 rounded-lg bg-rose-50 text-rose-700 hover:bg-rose-100 text-xs font-semibold"
                      >
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {seatsTarget && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-sm p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="add-seats-title"
        >
          <form
            onSubmit={handleAddSeatsSubmit}
            noValidate
            className="bg-white rounded-2xl shadow-xl max-w-sm w-full p-6 space-y-4"
          >
            <h2 id="add-seats-title" className="text-lg font-bold text-slate-900">
              Add Seats — {seatsTarget.name}
            </h2>
            <div>
              <label htmlFor="seats-increment" className="block text-sm font-medium text-slate-700 mb-1">
                Additional seats (max {MAX_SEATS_TO_ADD})
              </label>
              <input
                id="seats-increment"
                type="number"
                min={1}
                max={MAX_SEATS_TO_ADD}
                step={1}
                required
                value={seatsToAdd}
                onChange={(e) => setSeatsToAdd(e.target.value)}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setSeatsTarget(null)}
                className="px-4 py-2 rounded-xl border border-slate-300 text-sm font-medium text-slate-700"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={addingSeats}
                className="px-4 py-2 rounded-xl bg-emerald-600 text-white text-sm font-semibold hover:bg-emerald-700 disabled:opacity-60"
              >
                {addingSeats ? "Adding..." : "Add Seats"}
              </button>
            </div>
          </form>
        </div>
      )}
    </main>
  );
}
