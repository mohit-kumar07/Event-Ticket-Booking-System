import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { ToastProvider } from "../context/ToastContext";
import { MyBookingsPage } from "../pages/MyBookingsPage";
import type { BookingItem } from "../types";

const futureIso = new Date(Date.now() + 86_400_000 * 5).toISOString();
const pastIso = new Date(Date.now() - 86_400_000).toISOString();
const nowIso = new Date().toISOString();

const bookingsMock: BookingItem[] = [
  {
    id: 10,
    eventId: 1,
    eventCode: "CONF-1",
    eventName: "Future Conf",
    eventVenue: "Tech Center",
    eventCategory: "conference",
    eventDateTime: futureIso,
    unitPrice: 50,
    tickets: 2,
    totalPrice: 100,
    bookedAt: nowIso,
    status: "CONFIRMED",
  },
  {
    id: 11,
    eventId: 2,
    eventCode: "CAN-2",
    eventName: "Cancelled Gig",
    eventVenue: "Club",
    eventCategory: "concert",
    eventDateTime: futureIso,
    unitPrice: 30,
    tickets: 1,
    totalPrice: 30,
    bookedAt: nowIso,
    status: "CANCELLED",
  },
  {
    id: 12,
    eventId: 3,
    eventCode: "PAST-3",
    eventName: "Past Match",
    eventVenue: "Stadium",
    eventCategory: "sports",
    eventDateTime: pastIso,
    unitPrice: 40,
    tickets: 1,
    totalPrice: 40,
    bookedAt: pastIso,
    status: "CONFIRMED",
  },
];

describe("MyBookingsPage", () => {
  it("shows Cancel button only for confirmed upcoming bookings and updates on cancel", async () => {
    const user = userEvent.setup();
    localStorage.setItem("eventpass_jwt", "fake-jwt");

    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = String(input);
      if (url.endsWith("/bookings/me")) {
        return new Response(JSON.stringify(bookingsMock), { status: 200 });
      }
      if (url.endsWith("/bookings/10/cancel")) {
        return new Response(
          JSON.stringify({ ...bookingsMock[0], status: "CANCELLED" }),
          { status: 200 }
        );
      }
      return new Response("{}", { status: 404 });
    });

    render(
      <MemoryRouter>
        <ToastProvider>
          <MyBookingsPage />
        </ToastProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText("Future Conf")).toBeInTheDocument();
    expect(screen.getByText("Cancelled Gig")).toBeInTheDocument();
    expect(screen.getByText("Past Match")).toBeInTheDocument();

    // Only one Cancel button should render (for Future Conf)
    const cancelButtons = screen.getAllByRole("button", { name: "Cancel" });
    expect(cancelButtons).toHaveLength(1);

    await user.click(cancelButtons[0]);

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/bookings/10/cancel",
        expect.objectContaining({ method: "POST" })
      );
    });

    await waitFor(() => {
      expect(screen.queryByRole("button", { name: "Cancel" })).not.toBeInTheDocument();
    });
  });
});
