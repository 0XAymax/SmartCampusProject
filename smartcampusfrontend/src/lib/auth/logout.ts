import type { QueryClient } from "@tanstack/react-query";
import { getSession, signOut } from "next-auth/react";
import { API_BASE_URL } from "@/lib/api/client";

export async function logout(queryClient: QueryClient) {
  try {
    const session = await getSession();
    if (session?.accessToken) {
      await fetch(`${API_BASE_URL}/api/auth/logout`, {
        method: "POST",
        headers: { Authorization: `Bearer ${session.accessToken}` },
        signal: AbortSignal.timeout(5000),
      });
    }
  } catch {
    // End the local session even if the backend cannot be reached.
  } finally {
    queryClient.clear();
    await signOut({ callbackUrl: "/sign-in" });
  }
}
