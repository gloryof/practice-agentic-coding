import { defineConfig } from "@playwright/test";
import base from "./playwright.config";
import security from "./playwright.security.config";

// 検査専用環境を使用し、開発用API・DBは起動しない。
export default defineConfig({
  ...security,
  testMatch: ["csrf.spec.ts", "authentication.spec.ts", "reservation.spec.ts"],
  grep: /全更新操作|利用登録、ログイン|検索結果から予約/,
  projects: base.projects,
});
