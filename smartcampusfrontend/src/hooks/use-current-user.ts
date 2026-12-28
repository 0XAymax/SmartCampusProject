"use client";

import { useQuery } from "@tanstack/react-query";
import { useSession } from "next-auth/react";
import { userService } from "@/services/user.service";

export function useCurrentUser() {
  const { data: session, status } = useSession();
  return useQuery({
    queryKey: ["current-user", session?.user?.email],
    queryFn: userService.me,
    enabled: status === "authenticated",
    retry: false,
  });
}
