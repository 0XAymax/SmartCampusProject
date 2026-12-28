"use client";

import { keepPreviousData, useMutation, useQuery } from "@tanstack/react-query";
import type { Period } from "@/lib/statistics/period";
import { statisticsService } from "@/services/statistics.service";

export function useRoomStatistics(period: Period | null) {
  return useQuery({
    queryKey: ["statistics", "rooms", period?.from, period?.to],
    queryFn: ({ signal }) => statisticsService.rooms(period!, signal),
    enabled: !!period,
    staleTime: 0,
    placeholderData: keepPreviousData,
  });
}

export function useExportRoomStatistics() {
  return useMutation({
    mutationFn: (period: Period) => statisticsService.roomsCsv(period),
    onSuccess: (csv, { from, to }) => {
      const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
      const link = document.createElement("a");
      link.href = url;
      link.download = `room-usage_${from}_${to}.csv`;
      link.click();
      // Revoking in the same task can cancel the download in some browsers.
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    },
  });
}
