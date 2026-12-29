"use client";

import { keepPreviousData, useMutation, useQuery } from "@tanstack/react-query";
import { downloadCsv } from "@/lib/csv";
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
    onSuccess: (csv, { from, to }) => downloadCsv(csv, `room-usage_${from}_${to}.csv`),
  });
}
