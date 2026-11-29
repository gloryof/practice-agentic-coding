import { expect, test } from "@playwright/test";
import { request as httpRequest, type IncomingHttpHeaders } from "node:http";

test("基盤ページと公開ヘルスチェックが応答する", async ({ page, request }) => {
  const browserErrors: string[] = [];
  page.on("console", (message) => {
    if (message.type() === "error") browserErrors.push(message.text());
  });
  page.on("pageerror", (error) => browserErrors.push(error.message));

  await page.goto("/");
  await expect(
    page.getByRole("heading", { name: "図書館の本を、もっと見つけやすく。" }),
  ).toBeVisible();
  const health = await request.get("/api/health");
  expect(health.status()).toBe(200);
  await expect(health.json()).resolves.toEqual({ status: "up" });
  expect(browserErrors).toEqual([]);
});

test("productionレスポンスに安全なヘッダーとリクエストごとのnonceがある", async ({ request }) => {
  const first = await request.get("/");
  const second = await request.get("/");
  const firstCsp = first.headers()["content-security-policy"];
  const secondCsp = second.headers()["content-security-policy"];

  expect(firstCsp).toContain("default-src 'self'");
  expect(firstCsp).toContain("'strict-dynamic'");
  expect(firstCsp).not.toContain("'unsafe-eval'");
  expect(firstCsp).not.toContain("'unsafe-inline'");
  expect(secondCsp).not.toBe(firstCsp);
  expect(first.headers()["x-content-type-options"]).toBe("nosniff");
  expect(first.headers()["x-frame-options"]).toBe("DENY");
  expect(first.headers()["referrer-policy"]).toBe("no-referrer");
});

test("エラー応答と静的資産のエラーにも安全なヘッダーがある", async ({ request }) => {
  for (const path of [
    "/missing-security-check",
    "/%00",
    "/_next/static/missing.js",
    "/_next/image?url=x&w=1&q=1",
  ]) {
    const response = await request.get(path, { maxRedirects: 0 });
    expect(response.status()).toBeGreaterThanOrEqual(400);
    expect(response.headers()["x-content-type-options"]).toBe("nosniff");
    expect(response.headers()["content-security-policy"]).toContain("frame-ancestors 'none'");
    expect(response.headers()["x-powered-by"]).toBeUndefined();
  }
  const forbidden = await request.post("/register", { maxRedirects: 0 });
  expect(forbidden.status()).toBe(403);
  expect(forbidden.headers()["x-content-type-options"]).toBe("nosniff");
  expect(forbidden.headers()["content-security-policy"]).toContain("'nonce-");
});

test("Next.jsの早期リダイレクトにも安全なヘッダーがある", async ({ baseURL }) => {
  const origin = new URL(baseURL ?? "http://127.0.0.1:3000");
  for (const [path, destination] of [
    ["//search", "/search"],
    ["/search/", "/search"],
    ["/search\\", "/search/"],
  ]) {
    const response = await rawGet(origin, path);
    expect(response.status).toBe(308);
    expect(response.headers.location).toBe(destination);
    expect(response.headers["x-content-type-options"]).toBe("nosniff");
    expect(response.headers["content-security-policy"]).toContain("default-src 'none'");
    expect(response.headers["x-frame-options"]).toBe("DENY");
    expect(response.headers["x-powered-by"]).toBeUndefined();
  }
});

// URLコンストラクターやfetchに変形パスを正規化させず、受信した応答を確認する。
function rawGet(
  origin: URL,
  path: string,
): Promise<{ status: number; headers: IncomingHttpHeaders }> {
  return new Promise((resolve, reject) => {
    const request = httpRequest(
      { hostname: origin.hostname, port: origin.port, path },
      (response) => {
        response.on("error", reject);
        response.on("end", () =>
          resolve({ status: response.statusCode ?? 0, headers: response.headers }),
        );
        response.resume();
      },
    );
    request.setTimeout(5_000, () => request.destroy(new Error("HTTP応答がタイムアウトしました")));
    request.on("error", reject);
    request.end();
  });
}

test("ブラウザからSpring APIへ直接通信しない", async ({ page }) => {
  const directRequests: string[] = [];
  page.on("request", (request) => {
    if (new URL(request.url()).port === "8080") directRequests.push(request.url());
  });
  await page.goto("/");
  await page.waitForLoadState("networkidle");
  expect(directRequests).toEqual([]);
});
