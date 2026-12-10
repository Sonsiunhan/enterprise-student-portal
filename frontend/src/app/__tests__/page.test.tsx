import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import Home from "../page";

describe("Home page", () => {
  it("renders the portal title and stack overview", () => {
    render(<Home />);

    expect(
      screen.getByRole("heading", { name: /Enterprise – Student Portal/i })
    ).toBeInTheDocument();
    expect(screen.getByText(/Next\.js · TypeScript/i)).toBeInTheDocument();
    expect(screen.getByText(/Java 21 · Spring Boot/i)).toBeInTheDocument();
  });
});
