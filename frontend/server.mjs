import { createServer } from "node:http";
import { randomUUID } from "node:crypto";
import next from "next";

import {
  FALLBACK_CONTENT_SECURITY_POLICY,
  SECURITY_HEADER_VALUES,
} from "./shared/security/headers.ts";

const port = Number(process.env.PORT || "3000");
const hostname = process.env.HOSTNAME_BIND || "0.0.0.0";
if (!Number.isInteger(port) || port < 1 || port > 65535) {
  throw new Error("PORTは1から65535の整数で指定してください。");
}

let handle;
const server = createServer((request, response) => {
  const startedAt = performance.now();
  for (const [name, value] of Object.entries(SECURITY_HEADER_VALUES)) {
    response.setHeader(name, value);
  }
  response.setHeader("Content-Security-Policy", FALLBACK_CONTENT_SECURITY_POLICY);
  void handle(request, response).catch(() => {
    // 要求・例外本文は記録せず、Next.jsの応答開始前だけ固定応答を返す。
    process.stderr.write(
      JSON.stringify({
        timestamp: new Date().toISOString(),
        level: "error",
        event: "bff_http_failure",
        method: request.method,
        route: "<http-handler>",
        requestId: randomUUID(),
        dependency: "bff",
        result: "failure",
        durationMs: Math.max(0, performance.now() - startedAt),
        errorClass: "unexpected",
      }) + "\n",
    );
    if (response.headersSent) {
      response.destroy();
      return;
    }
    response.writeHead(500, { "Content-Type": "text/plain; charset=utf-8" });
    response.end("Internal Server Error");
  });
});

const app = next({ dev: false, hostname, port, httpServer: server });
await app.prepare();
handle = app.getRequestHandler();
server.listen(port, hostname, () => {
  process.stdout.write(
    JSON.stringify({
      timestamp: new Date().toISOString(),
      level: "info",
      event: "bff_http_ready",
    }) + "\n",
  );
});

let stopping = false;
function shutdown() {
  if (stopping) return;
  stopping = true;
  server.close(() => {
    void app.close().then(
      () => process.exit(0),
      () => process.exit(1),
    );
  });
}
process.on("SIGTERM", shutdown);
process.on("SIGINT", shutdown);
server.on("error", () => {
  process.stderr.write(
    JSON.stringify({
      timestamp: new Date().toISOString(),
      level: "error",
      event: "bff_http_start_failure",
      result: "failure",
      errorClass: "listener",
    }) + "\n",
  );
  process.exit(1);
});
