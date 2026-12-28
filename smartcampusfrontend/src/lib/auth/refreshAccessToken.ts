let inFlightRefresh: Promise<string | null> | null = null;

export async function refreshAccessToken(): Promise<string | null> {
  if (inFlightRefresh) return inFlightRefresh;

  inFlightRefresh = fetch("/api/auth/refresh", { method: "POST" })
    .then(async (res) => {
      if (!res.ok) return null;
      const data = await res.json();
      return data.access_token ?? null;
    })
    .catch(() => null)
    .finally(() => {
      inFlightRefresh = null;
    });

  return inFlightRefresh;
}
