import type { NextRequest } from "next/server";
import { NextResponse } from "next/server";
import { isSameOrigin } from "@/shared/security/origin";

import {
  buildContentSecurityPolicy,
  createRequestNonce,
  SECURITY_HEADER_VALUES,
} from "@/shared/security/headers";

export function proxy(request: NextRequest): NextResponse {
  const nonce = createRequestNonce();
  const isDevelopment = process.env.NODE_ENV === "development";
  const isHttps = request.nextUrl.protocol === "https:";
  const contentSecurityPolicy = buildContentSecurityPolicy(nonce, {
    development: isDevelopment,
    https: isHttps,
  });

  const requestHeaders = new Headers(request.headers);
  requestHeaders.set("x-nonce", nonce);
  requestHeaders.set("Content-Security-Policy", contentSecurityPolicy);

  const unsafeMethod = !["GET", "HEAD", "OPTIONS"].includes(request.method);
  const expectedOrigin = `${request.nextUrl.protocol}//${request.headers.get("host")}`;
  const response =
    unsafeMethod && !isSameOrigin(request.headers.get("origin"), expectedOrigin)
      ? new NextResponse(null, { status: 403 })
      : NextResponse.next({ request: { headers: requestHeaders } });
  response.headers.set("Content-Security-Policy", contentSecurityPolicy);
  for (const [name, value] of Object.entries(SECURITY_HEADER_VALUES)) {
    response.headers.set(name, value);
  }
  if (isHttps) {
    response.headers.set("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
  }
  return response;
}

export const config = {
  matcher: [
    {
      source: "/((?!_next/static|_next/image|favicon.ico).*)",
    },
  ],
};
