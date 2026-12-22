// @vitest-environment happy-dom
import { afterEach, beforeEach, describe, expect, it } from "vitest";

import { focusTrap } from "./focus-trap.js";

/** @type {HTMLElement} */
let outsideButton;
/** @type {HTMLDivElement} */
let dialog;
/** @type {HTMLButtonElement} */
let first;
/** @type {HTMLButtonElement} */
let last;

beforeEach(() => {
  document.body.innerHTML = "";
  document.body.style.overflow = "";

  outsideButton = document.createElement("button");
  outsideButton.textContent = "outside";
  document.body.appendChild(outsideButton);
  outsideButton.focus();

  dialog = document.createElement("div");
  first = document.createElement("button");
  first.textContent = "first";
  const middle = document.createElement("button");
  middle.textContent = "middle";
  last = document.createElement("button");
  last.textContent = "last";
  dialog.append(first, middle, last);
  document.body.appendChild(dialog);
});

afterEach(() => {
  document.body.innerHTML = "";
  document.body.style.overflow = "";
});

/** @param {HTMLElement} target @param {boolean} [shiftKey] */
function tab(target, shiftKey = false) {
  const event = new KeyboardEvent("keydown", {
    key: "Tab",
    shiftKey,
    cancelable: true,
    bubbles: true,
  });
  target.dispatchEvent(event);
  return event;
}

describe("focus-trap (M4)", () => {
  it("focuses the dialog container on mount", () => {
    const release = focusTrap(dialog);
    expect(document.activeElement).toBe(dialog);
    expect(dialog.getAttribute("tabindex")).toBe("-1");
    release();
  });

  it("wraps Tab from the last focusable back to the first", () => {
    const release = focusTrap(dialog);
    last.focus();
    const event = tab(dialog);
    expect(event.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(first);
    release();
  });

  it("wraps Shift+Tab from the first focusable back to the last", () => {
    const release = focusTrap(dialog);
    first.focus();
    const event = tab(dialog, true);
    expect(event.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(last);
    release();
  });

  it("locks body scroll while active and restores it on release", () => {
    document.body.style.overflow = "auto";
    const release = focusTrap(dialog);
    expect(document.body.style.overflow).toBe("hidden");
    release();
    expect(document.body.style.overflow).toBe("auto");
  });

  it("restores focus to the previously-focused element on release", () => {
    expect(document.activeElement).toBe(outsideButton);
    const release = focusTrap(dialog);
    expect(document.activeElement).toBe(dialog);
    release();
    expect(document.activeElement).toBe(outsideButton);
  });

  it("does not fight over the body scroll lock across two stacked traps", () => {
    const releaseOuter = focusTrap(dialog);
    const dialog2 = document.createElement("div");
    const btn2 = document.createElement("button");
    dialog2.appendChild(btn2);
    document.body.appendChild(dialog2);
    const releaseInner = focusTrap(dialog2);

    expect(document.body.style.overflow).toBe("hidden");
    releaseInner();
    // Outer trap is still active — lock must stay held.
    expect(document.body.style.overflow).toBe("hidden");
    releaseOuter();
    expect(document.body.style.overflow).toBe("");
  });
});
