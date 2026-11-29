import { describe, expect, it } from "vitest";
import { isSameOrigin } from "../origin";

describe("Origin検証", () => {
  it("同一Originを許可する", () => {
    expect(isSameOrigin("http://localhost:3000", "http://localhost:3000")).toBe(true);
  });
  it.each([
    null,
    "",
    "null",
    "invalid",
    "http://evil.example",
    "https://localhost:3000",
    "http://localhost:3001",
    "http://localhost:3000/path",
  ])("欠落または不正なOriginを拒否する: %s", (origin) => {
    expect(isSameOrigin(origin, "http://localhost:3000")).toBe(false);
  });
});
