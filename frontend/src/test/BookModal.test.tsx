import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { BookModal } from "../components/BookModal";
import type { EventItem } from "../types";

const futureIso = new Date(Date.now() + 86_400_000 * 5).toISOString();

const baseEvent: EventItem = {
  id: 1,
  code: "ROCK-01",
  name: "Arena Rock",
  venue: "Main Arena",
  category: "concert",
  dateTime: futureIso,
  price: 50,
  seatsAvailable: 20,
};

describe("BookModal", () => {
  it("caps ticket selection at 5 when more than 5 seats are available", async () => {
    const user = userEvent.setup();
    const fetchMock = vi.spyOn(globalThis, "fetch");

    render(<BookModal event={baseEvent} onClose={vi.fn()} onBooked={vi.fn()} />);

    expect(screen.getByLabelText("Number of tickets (max 5)")).toHaveAttribute("max", "5");

    const input = screen.getByLabelText(/number of tickets/i);
    await user.clear(input);
    await user.type(input, "6");
    await user.click(screen.getByRole("button", { name: "Confirm Booking" }));

    expect(await screen.findByText("Choose a whole number between 1 and 5.")).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("caps ticket selection at seatsAvailable when fewer than 5 seats remain", () => {
    render(
      <BookModal
        event={{ ...baseEvent, seatsAvailable: 3 }}
        onClose={vi.fn()}
        onBooked={vi.fn()}
      />
    );

    expect(screen.getByLabelText("Number of tickets (max 3)")).toHaveAttribute("max", "3");
  });

  it("allows booking up to 5 tickets", async () => {
    const user = userEvent.setup();
    const onBooked = vi.fn();
    localStorage.setItem("eventpass_jwt", "user-jwt");

    const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValue(
      new Response(JSON.stringify({ id: 10, tickets: 5 }), { status: 201 })
    );

    render(<BookModal event={baseEvent} onClose={vi.fn()} onBooked={onBooked} />);

    const input = screen.getByLabelText(/number of tickets/i);
    await user.clear(input);
    await user.type(input, "5");
    await user.click(screen.getByRole("button", { name: "Confirm Booking" }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/events/1/book",
        expect.objectContaining({
          method: "POST",
          body: JSON.stringify({ tickets: 5 }),
        })
      );
    });
    expect(onBooked).toHaveBeenCalledWith("Arena Rock", 5);
  });
});
