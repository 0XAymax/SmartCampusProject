import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "standalone",
  async redirects() {
    return [{ source: "/dashboard/:path*", destination: "/admin/dashboard/:path*", permanent: false }];
  },
};

export default nextConfig;
