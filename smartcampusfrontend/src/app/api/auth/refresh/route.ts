import { NextResponse } from "next/server";

/**
 * SmartCampus does not use refresh tokens.
 * This route is kept as a no-op stub so existing imports don't break.
 */
export async function POST(): Promise<NextResponse> {
  return NextResponse.json(
    { error: "Refresh tokens are not supported" },
    { status: 501 }
  );
}
