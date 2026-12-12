import type { FormEvent } from "react";
import type { SearchFilters } from "../types";

interface SearchBarProps {
  filters: SearchFilters;
  onChange: (next: SearchFilters) => void;
  onSearch: () => void;
  onReset: () => void;
  loading: boolean;
}

export function SearchBar({ filters, onChange, onSearch, onReset, loading }: SearchBarProps) {
  const updateField = (field: keyof SearchFilters, value: string) => {
    onChange({ ...filters, [field]: value });
  };

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault();
    onSearch();
  };

  return (
    <form
      onSubmit={handleSubmit}
      className="bg-white rounded-2xl border border-slate-200 shadow-sm p-4 sm:p-5 space-y-4"
    >
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div>
          <label htmlFor="search-name" className="block text-xs font-medium text-slate-600 mb-1">
            Event name
          </label>
          <input
            id="search-name"
            type="text"
            placeholder="e.g. Symphony, Summit"
            value={filters.name}
            onChange={(e) => updateField("name", e.target.value)}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div>
          <label htmlFor="search-venue" className="block text-xs font-medium text-slate-600 mb-1">
            Venue
          </label>
          <input
            id="search-venue"
            type="text"
            placeholder="e.g. Grand Hall"
            value={filters.venue}
            onChange={(e) => updateField("venue", e.target.value)}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>

        <div>
          <label htmlFor="search-category" className="block text-xs font-medium text-slate-600 mb-1">
            Category
          </label>
          <select
            id="search-category"
            value={filters.category}
            onChange={(e) => updateField("category", e.target.value)}
            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white focus:outline-none focus:ring-2 focus:ring-indigo-500"
          >
            <option value="">All categories</option>
            <option value="concert">Concert</option>
            <option value="conference">Conference</option>
            <option value="sports">Sports</option>
            <option value="theatre">Theatre</option>
          </select>
        </div>

        <div className="grid grid-cols-2 gap-2">
          <div>
            <label htmlFor="search-min-price" className="block text-xs font-medium text-slate-600 mb-1">
              Min price ($)
            </label>
            <input
              id="search-min-price"
              type="number"
              min={0}
              step="0.01"
              placeholder="0"
              value={filters.minPrice}
              onChange={(e) => updateField("minPrice", e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
          <div>
            <label htmlFor="search-max-price" className="block text-xs font-medium text-slate-600 mb-1">
              Max price ($)
            </label>
            <input
              id="search-max-price"
              type="number"
              min={0}
              step="0.01"
              placeholder="500"
              value={filters.maxPrice}
              onChange={(e) => updateField("maxPrice", e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
        </div>
      </div>

      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-3">
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 sm:max-w-md w-full">
          <div>
            <label htmlFor="search-date-from" className="block text-xs font-medium text-slate-600 mb-1">
              From date
            </label>
            <input
              id="search-date-from"
              type="date"
              value={filters.dateFrom}
              onChange={(e) => updateField("dateFrom", e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
          <div>
            <label htmlFor="search-date-to" className="block text-xs font-medium text-slate-600 mb-1">
              To date
            </label>
            <input
              id="search-date-to"
              type="date"
              value={filters.dateTo}
              onChange={(e) => updateField("dateTo", e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
            />
          </div>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={onReset}
            className="px-4 py-2 rounded-xl border border-slate-300 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Reset
          </button>
          <button
            type="submit"
            disabled={loading}
            className="px-5 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold hover:bg-indigo-700 disabled:opacity-60"
          >
            {loading ? "Searching..." : "Search"}
          </button>
        </div>
      </div>
    </form>
  );
}
