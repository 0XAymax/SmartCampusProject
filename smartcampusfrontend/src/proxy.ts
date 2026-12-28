import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";
import { auth } from "@/lib/auth/auth";


const AUTH_ROUTES: string[] = ["/sign-in"];

const PROTECTED_PREFIXES: string[] = ["/admin", "/portal", "/dashboard", "/onboarding", "/settings", "/change-password"];

function isProtected(pathname: string): boolean {
  return PROTECTED_PREFIXES.some((prefix) => pathname.startsWith(prefix));
}
function isAuthRoute(pathname: string): boolean {
  return AUTH_ROUTES.includes(pathname);
}

export async function proxy(request: NextRequest): Promise<NextResponse> {
  const session = await auth();
  const { pathname } = request.nextUrl;
  const isAuthenticated = !!session?.user;

  if (!isAuthenticated && isProtected(pathname)) {
    const signInUrl = new URL("/sign-in", request.url);
    return NextResponse.redirect(signInUrl);
  }

  if (isAuthenticated && isAuthRoute(pathname)) {
    const dashboardUrl = new URL("/admin/dashboard", request.url);
    return NextResponse.redirect(dashboardUrl);
  }

  return NextResponse.next();
}

export const config = {
  matcher: ["/((?!_next/static|_next/image|favicon\\.ico|api/auth/.*).*)"],
};
