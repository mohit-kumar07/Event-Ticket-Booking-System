import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { AppRoutes } from "../App";
import { AuthProvider } from "../context/AuthContext";
import { ToastProvider } from "../context/ToastContext";
import type { EventItem } from "../types";

const futureIso = new Date(Date.now() + 86_400_000 * 7).toISOString();

function renderAppAt(initialPath: string) {
  return render(
    <MemoryRouter initialEntries={[initialPath]}>
      <ToastProvider>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </ToastProvider>
    </MemoryRouter>
  );
}

describe("Routing, Role-based Admin UI, Search and Booking flow", () => {
  it("redirects unauthenticated user to login page", () => {
    renderAppAt("/");
    expect(screen.getByRole("heading", { name: /sign in to eventpass/i })).toBeInTheDocument();
  });

  it("hides Admin Panel for normal user, supports search and booking", async () => {
    const user = userEvent.setup();
    localStorage.setItem("eventpass_jwt", "user-jwt");
    localStorage.setItem(
      "eventpass_user",
      JSON.stringify({ id: 2, name: "Alice", email: "alice@example.com", role: "USER" })
    );

    const events: EventItem[] = [
      {
        id: 1,
        code: "ROCK-1",
        name: "Indie Concert",
        venue: "Main Arena",
        category: "concert",
        dateTime: futureIso,
        price: 45,
        seatsAvailable: 20,
      },
    ];

    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = String(input);
      if (url === "/api/events") {
        return new Response(JSON.stringify(events), { status: 200 });
      }
      if (url.startsWith("/api/events/search")) {
        return new Response(JSON.stringify(events), { status: 200 });
      }
      if (url === "/api/events/1/book") {
        return new Response(
          JSON.stringify({
            id: 50,
            eventId: 1,
            eventCode: "ROCK-1",
            eventName: "Indie Concert",
            eventVenue: "Main Arena",
            eventCategory: "concert",
            eventDateTime: futureIso,
            unitPrice: 45,
            tickets: 2,
            totalPrice: 90,
            bookedAt: new Date().toISOString(),
            status: "CONFIRMED",
          }),
          { status: 201 }
        );
      }
      return new Response("{}", { status: 404 });
    });

    renderAppAt("/");

    expect(await screen.findByText("Indie Concert")).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Admin Panel" })).not.toBeInTheDocument();

    await user.type(screen.getByLabelText("Event name"), "Indie");
    await user.click(screen.getByRole("button", { name: "Search" }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/events/search?name=Indie",
        expect.anything()
      );
    });

    await user.click(screen.getByRole("button", { name: "Book" }));
    const ticketInput = screen.getByLabelText(/number of tickets/i);
    await user.clear(ticketInput);
    await user.type(ticketInput, "2");
    await user.click(screen.getByRole("button", { name: "Confirm Booking" }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/events/1/book",
        expect.objectContaining({
          method: "POST",
          body: JSON.stringify({ tickets: 2 }),
        })
      );
    });
  });

  it("shows Admin Panel link only for ADMIN users", async () => {
    localStorage.setItem("eventpass_jwt", "admin-jwt");
    localStorage.setItem(
      "eventpass_user",
      JSON.stringify({ id: 1, name: "System Admin", email: "admin@eventbooking.com", role: "ADMIN" })
    );

    vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response(JSON.stringify([]), { status: 200 }));

    renderAppAt("/");

    expect(await screen.findByRole("link", { name: "Admin Panel" })).toBeInTheDocument();
  });
});
