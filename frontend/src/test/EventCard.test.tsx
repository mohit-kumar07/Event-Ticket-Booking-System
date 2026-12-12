import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { EventCard } from "../components/EventCard";
import type { EventItem } from "../types";

const futureIso = new Date(Date.now() + 86_400_000 * 3).toISOString();
const pastIso = new Date(Date.now() - 86_400_000).toISOString();

const baseEvent: EventItem = {
  id: 1,
  code: "JAZZ-01",
  name: "Midnight Jazz",
  venue: "Blue Note",
  category: "concert",
  dateTime: futureIso,
  price: 55,
  seatsAvailable: 12,
};

describe("EventCard", () => {
  it("enables Book button for upcoming event with seats and calls handler", async () => {
    const user = userEvent.setup();
    const onBookClick = vi.fn();

    render(<EventCard event={baseEvent} onBookClick={onBookClick} />);

    const button = screen.getByRole("button", { name: "Book" });
    expect(button).toBeEnabled();
    await user.click(button);
    expect(onBookClick).toHaveBeenCalledWith(baseEvent);
  });

  it("disables button when sold out", () => {
    render(
      <EventCard
        event={{ ...baseEvent, seatsAvailable: 0 }}
        onBookClick={vi.fn()}
      />
    );

    const button = screen.getByRole("button", { name: "Sold Out" });
    expect(button).toBeDisabled();
  });

  it("disables button when event has already started", () => {
    render(
      <EventCard
        event={{ ...baseEvent, dateTime: pastIso }}
        onBookClick={vi.fn()}
      />
    );

    const button = screen.getByRole("button", { name: "Already Started" });
    expect(button).toBeDisabled();
  });
});
