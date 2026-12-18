import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { ToastProvider } from "../context/ToastContext";
import { AdminPage } from "../pages/AdminPage";
import type { EventItem } from "../types";

const futureIso = "2026-12-25T19:30:00";

describe("AdminPage", () => {
  it("lists events, creates an event, and adds up to 5 seats", async () => {
    const user = userEvent.setup();
    localStorage.setItem("eventpass_jwt", "admin-jwt");

    let currentEvents: EventItem[] = [
      {
        id: 1,
        code: "GALA-01",
        name: "Winter Gala",
        venue: "Opera House",
        category: "theatre",
        dateTime: futureIso,
        price: 120,
        seatsAvailable: 40,
      },
    ];

    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation(async (input, init) => {
      const url = String(input);
      if (url === "/api/events/search" && (!init?.method || init.method === "GET")) {
        return new Response(JSON.stringify(currentEvents), { status: 200 });
      }
      if (url === "/api/events" && init?.method === "POST") {
        const created: EventItem = {
          id: 2,
          code: "TECH-99",
          name: "Tech Summit",
          venue: "Expo Center",
          category: "conference",
          dateTime: futureIso,
          price: 199,
          seatsAvailable: 100,
        };
        currentEvents = [...currentEvents, created];
        return new Response(JSON.stringify(created), { status: 201 });
      }
      if (url === "/api/events/1/add-seats" && init?.method === "POST") {
        const updated = { ...currentEvents[0], seatsAvailable: 45 };
        currentEvents = [updated, ...currentEvents.slice(1)];
        return new Response(JSON.stringify(updated), { status: 200 });
      }
      return new Response("{}", { status: 404 });
    });

    render(
      <MemoryRouter>
        <ToastProvider>
          <AdminPage />
        </ToastProvider>
      </MemoryRouter>
    );

    expect(await screen.findByText("Winter Gala")).toBeInTheDocument();

    // Reject adding > 5 seats
    await user.click(screen.getByRole("button", { name: "Add Seats" }));
    const seatsInput = screen.getByLabelText("Additional seats (max 5)");
    expect(seatsInput).toHaveAttribute("max", "5");
    await user.clear(seatsInput);
    await user.type(seatsInput, "6");
    const seatsDialogSubmit = screen.getAllByRole("button", { name: "Add Seats" }).at(-1)!;
    await user.click(seatsDialogSubmit);

    expect(
      await screen.findByText("Seats must be a whole number between 1 and 5")
    ).toBeInTheDocument();
    expect(fetchMock).not.toHaveBeenCalledWith("/api/events/1/add-seats", expect.anything());

    // Add 5 seats to existing event
    await user.clear(seatsInput);
    await user.type(seatsInput, "5");
    await user.click(seatsDialogSubmit);

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/events/1/add-seats",
        expect.objectContaining({
          method: "POST",
          body: JSON.stringify({ seats: 5 }),
        })
      );
    });
    expect(await screen.findByText("45")).toBeInTheDocument();

    // Create a new event
    await user.click(screen.getByRole("button", { name: "+ Add Event" }));
    await user.type(screen.getByLabelText("Event code"), "TECH-99");
    await user.type(screen.getByLabelText("Name"), "Tech Summit");
    await user.type(screen.getByLabelText("Venue"), "Expo Center");
    await user.selectOptions(screen.getByLabelText("Category"), "conference");
    await user.type(screen.getByLabelText(/Date/i), "2026-12-25T19:30");
    await user.type(screen.getByLabelText("Price ($)"), "199");
    await user.type(screen.getByLabelText("Seats"), "100");
    await user.click(screen.getByRole("button", { name: "Create Event" }));

    expect(await screen.findByText("Tech Summit")).toBeInTheDocument();
  });
});
