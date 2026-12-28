"use client";

import { useQuery } from "@tanstack/react-query";
import { clubService } from "@/services/club.service";

export function useMyClubs(userId: string, isStudent: boolean) {
  return useQuery({ queryKey: ["clubs", "mine", userId], queryFn: clubService.mine,
    enabled: !!userId && isStudent, staleTime: 0, refetchOnWindowFocus: true });
}
