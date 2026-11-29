import { defineConfig } from "@playwright/test";
import base from "./playwright.config";
import security from "./playwright.security.config";

// 起動・片付けは検査専用ランナーへ委ね、全対応ブラウザでHTTP契約を確認する。
export default defineConfig({
  ...security,
  testMatch: "foundation.spec.ts",
  projects: base.projects,
});
