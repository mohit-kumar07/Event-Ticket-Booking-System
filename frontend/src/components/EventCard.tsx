import type { EventCategory, EventItem } from "../types";

const CATEGORY_STYLES: Record<EventCategory, string> = {
  concert: "bg-purple-100 text-purple-800",
  conference: "bg-sky-100 text-sky-800",
  sports: "bg-emerald-100 text-emerald-800",
  theatre: "bg-rose-100 text-rose-800",
};

export function formatEventDate(iso: string): string {
  const date = new Date(iso);
  return date.toLocaleString(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  });
}

export function formatCurrency(amount: number): string {
  return `$${Number(amount).toFixed(2)}`;
}

interface EventCardProps {
  event: EventItem;
  onBookClick: (event: EventItem) => void;
}

export function EventCard({ event, onBookClick }: EventCardProps) {
  const isSoldOut = event.seatsAvailable <= 0;
  const hasStarted = new Date(event.dateTime).getTime() <= Date.now();
  const disabled = isSoldOut || hasStarted;

  const buttonLabel = isSoldOut
    ? "Sold Out"
    : hasStarted
      ? "Already Started"
      : "Book";

  return (
    <article className="bg-white rounded-2xl border border-slate-200 shadow-sm hover:shadow-md transition-shadow p-5 flex flex-col justify-between gap-4">
      <div className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <span
            className={`px-2.5 py-1 rounded-full text-xs font-semibold capitalize ${CATEGORY_STYLES[event.category]}`}
          >
            {event.category}
          </span>
          <span className="text-xs font-mono text-slate-500 bg-slate-100 px-2 py-0.5 rounded">
            {event.code}
          </span>
        </div>

        <div>
          <h3 className="text-lg font-bold text-slate-900 leading-snug">{event.name}</h3>
          <p className="text-sm text-slate-600 mt-1">{event.venue}</p>
        </div>

        <div className="text-sm text-slate-600 space-y-1 pt-1 border-t border-slate-100">
          <div className="flex items-center justify-between">
            <span className="text-slate-500">Date</span>
            <span className="font-medium text-slate-800">{formatEventDate(event.dateTime)}</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-slate-500">Price</span>
            <span className="font-semibold text-slate-900">{formatCurrency(event.price)}</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-slate-500">Seats left</span>
            <span
              className={`font-semibold ${
                isSoldOut ? "text-rose-600" : "text-emerald-700"
              }`}
            >
              {event.seatsAvailable}
            </span>
          </div>
        </div>
      </div>

      <button
        type="button"
        disabled={disabled}
        onClick={() => onBookClick(event)}
        className={`w-full py-2.5 px-4 rounded-xl text-sm font-semibold transition-colors ${
          disabled
            ? "bg-slate-200 text-slate-500 cursor-not-allowed"
            : "bg-indigo-600 text-white hover:bg-indigo-700 active:bg-indigo-800"
        }`}
      >
        {buttonLabel}
      </button>
    </article>
  );
}
