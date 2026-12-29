"use client";

import {
  QueryClient,
  QueryClientProvider,
  MutationCache,
  QueryCache,
} from "@tanstack/react-query";
import { ReactQueryDevtools } from "@tanstack/react-query-devtools";
import { SessionProvider } from "next-auth/react";
import type { Session } from "next-auth";
import { useState } from "react";
import { toast } from "sonner";
import { ApiError } from "@/lib/api/client";
import { AlertProvider } from "@/contexts/AlertContext";

function handleError(error: unknown): void {
  if (error instanceof ApiError) {
    toast.error(error.userMessage);
  } else {
    toast.error("Something went wrong, please try again");
  }
}

export function QueryProvider({
  children,
  session,
}: {
  children: React.ReactNode;
  session?: Session | null;
}) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        mutationCache: new MutationCache({
          // `meta.silent` is for pages that show the error themselves.
          onError: (error, _variables, _result, mutation) => {
            if (!mutation.meta?.silent) handleError(error);
          },
        }),
        queryCache: new QueryCache({
          onError: (error, query) => {
            // Only surface the toast when there is no cached data —
            // background refetch failures should fail silently.
            if (query.state.data === undefined) {
              handleError(error);
            }
          },
        }),
        defaultOptions: {
          queries: {
            staleTime: 1000 * 60,
            gcTime: 1000 * 60 * 10,
            retry: (failureCount, error: unknown) => {
              const status = (error as { status?: number })?.status;
              // Do not retry 4xx client errors (except 408 Request Timeout
              // and 429 Too Many Requests which are worth retrying).
              if (
                status !== undefined &&
                status >= 400 &&
                status < 500 &&
                status !== 408 &&
                status !== 429
              ) {
                return false;
              }
              // Retry up to 3 times for 500+ server errors or 0 (network error).
              return failureCount < 3;
            },
            retryDelay: (attemptIndex) =>
              Math.min(attemptIndex * 1000, 5000),
            refetchOnWindowFocus: false,
          },
          mutations: {
            retry: false,
          },
        },
      })
  );

  return (
    <QueryClientProvider client={queryClient}>
      <SessionProvider session={session}>
        <AlertProvider>{children}</AlertProvider>
      </SessionProvider>
      {process.env.NODE_ENV === "development" && (
        <ReactQueryDevtools initialIsOpen={false} buttonPosition="bottom-right" />
      )}
    </QueryClientProvider>
  );
}
