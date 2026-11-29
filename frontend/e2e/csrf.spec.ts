import { randomUUID } from "node:crypto";
import { expect, test, type Locator, type Page } from "@playwright/test";

const password = "ValidPassword1!";

test("全更新操作で不正Originを副作用なく拒否する", async ({ browser, browserName }) => {
  const context = await browser.newContext();
  const page = await context.newPage();
  try {
    const email = `csrf-${browserName}-${randomUUID()}@example.com`;
    await page.goto("http://127.0.0.1:3000/register");
    await page.getByLabel("メールアドレス").fill(email);
    await page.getByLabel("パスワード").fill(password);
    await rejectInvalidOrigins(
      page,
      page.locator("form").filter({ has: page.getByLabel("メールアドレス") }),
    );
    const registration = await submitSameOrigin(
      page,
      page.locator("form").filter({ has: page.getByLabel("メールアドレス") }),
    );
    expect(registration.status()).toBe(303);
    await page.goto("http://127.0.0.1:3000/login");

    await page.getByLabel("メールアドレス").fill(email);
    await page.getByLabel("パスワード").fill(password);
    await rejectInvalidOrigins(
      page,
      page.locator("form").filter({ has: page.getByLabel("メールアドレス") }),
    );
    expect(
      (await context.cookies()).filter((cookie) => cookie.name === "book_vista_session"),
    ).toEqual([]);
    await page.goto("http://127.0.0.1:3000/");
    await expect(page.getByRole("link", { name: "ログインする" })).toBeVisible();
    await page.goto("http://127.0.0.1:3000/login");
    await page.getByLabel("メールアドレス").fill(email);
    await page.getByLabel("パスワード").fill(password);
    const login = await submitSameOrigin(
      page,
      page.locator("form").filter({ has: page.getByLabel("メールアドレス") }),
    );
    expect(login.status()).toBe(303);
    await page.goto("http://127.0.0.1:3000/");

    const logout = page.getByRole("banner").locator("form");
    await rejectInvalidOrigins(page, logout);
    await page.reload();
    await expect(page.getByRole("heading", { name: "ログインしています" })).toBeVisible();

    const isbn = { chromium: "9780000000002", firefox: "9780000000005", webkit: "9780000000008" }[
      browserName
    ];
    await page.goto(`http://127.0.0.1:3000/search?isbn=${isbn}`);
    const book = page.getByRole("article").first();
    await rejectInvalidOrigins(page, book.locator("form"));
    const reservation = await submitSameOrigin(page, book.locator("form"));
    expect(reservation.status()).toBe(200);
    expect(await reservation.text()).toContain("予約を受け付けました");

    const loggedOut = await submitSameOrigin(page, page.getByRole("banner").locator("form"));
    expect(loggedOut.status()).toBe(303);
    await page.goto("http://127.0.0.1:3000/");
    await expect(page.getByRole("link", { name: "ログインする" })).toBeVisible();
  } finally {
    await context.close();
  }
});

async function submitSameOrigin(page: Page, form: Locator) {
  const fields = await readActionFields(page, form);
  return page.context().request.post(page.url(), {
    headers: { Origin: new URL(page.url()).origin },
    multipart: fields as Record<string, string>,
    maxRedirects: 0,
  });
}

async function rejectInvalidOrigins(page: Page, form: Locator): Promise<void> {
  const fields = await readActionFields(page, form);
  const target = page.url();
  const origins = [
    undefined,
    "",
    "null",
    "invalid",
    "http://evil.example",
    "https://127.0.0.1:3000",
    "http://127.0.0.1:3001",
  ];
  for (const origin of origins) {
    const response = await page.context().request.post(target, {
      headers: {
        ...(origin === undefined ? {} : { Origin: origin }),
        "next-router-prefetch": "1",
        purpose: "prefetch",
        "x-forwarded-host": "evil.example",
      },
      multipart: fields as Record<string, string>,
      maxRedirects: 0,
    });
    expect(response.status()).toBe(403);
    expect(response.headers()["set-cookie"]).toBeUndefined();
  }
}

async function readActionFields(page: Page, form: Locator): Promise<Record<string, string>> {
  const values = await form.evaluate((element) =>
    Object.fromEntries(new FormData(element as HTMLFormElement).entries()),
  );
  const response = await page.context().request.get(page.url());
  expect(response.status()).toBe(200);
  const html = await response.text();
  const required = "email" in values ? "email" : "bookProductId" in values ? "bookProductId" : null;
  const hidden = await page.evaluate(
    ({ html, required }) => {
      const document = new DOMParser().parseFromString(html, "text/html");
      const form = required
        ? Array.from(document.querySelectorAll("form")).find((candidate) =>
            candidate.querySelector(`input[name="${required}"]`),
          )
        : document.querySelector("header form");
      if (!form) throw new Error("Actionフォームがありません");
      return Object.fromEntries(
        Array.from(form.querySelectorAll<HTMLInputElement>("input[type=hidden]")).map((input) => [
          input.name,
          input.value,
        ]),
      );
    },
    { html, required },
  );
  return { ...hidden, ...values } as Record<string, string>;
}
