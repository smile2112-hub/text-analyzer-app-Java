import { fireEvent, render, screen } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import App from "./App.jsx";

function jsonResponse(body) {
  return {
    ok: true,
    status: 200,
    text: async () => JSON.stringify(body)
  };
}

describe("Text Analyzer form", () => {
  beforeEach(() => {
    vi.stubGlobal("fetch", vi.fn((path) => Promise.resolve(
      jsonResponse(path === "/api/auth/me" ? { email: "reader@example.com" } : [])
    )));
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("renders exactly ten text boxes and enables submission only when each has 150–250 words", async () => {
    render(<App />);

    await screen.findByLabelText("Text 01");
    const textboxes = screen.getAllByRole("textbox");
    const submitButton = screen.getByRole("button", { name: /Analyze all 10/ });

    expect(textboxes).toHaveLength(10);
    expect(submitButton.disabled).toBe(true);

    const validText = Array.from({ length: 150 }, () => "word").join(" ");
    textboxes.forEach((textbox) => {
      fireEvent.change(textbox, { target: { value: validText } });
    });

    expect(submitButton.disabled).toBe(false);
  });
});
