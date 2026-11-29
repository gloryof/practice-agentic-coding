import type { NextConfig } from "next";
import {
  FALLBACK_CONTENT_SECURITY_POLICY,
  SECURITY_HEADER_VALUES,
} from "./shared/security/headers";

const nextConfig: NextConfig = {
  agentRules: false,
  output: "standalone",
  typedRoutes: true,
  poweredByHeader: false,
  headers() {
    return [
      {
        source: "/:path*",
        headers: Object.entries({
          ...SECURITY_HEADER_VALUES,
          "Content-Security-Policy": FALLBACK_CONTENT_SECURITY_POLICY,
        }).map(([key, value]) => ({ key, value })),
      },
    ];
  },
};

export default nextConfig;
