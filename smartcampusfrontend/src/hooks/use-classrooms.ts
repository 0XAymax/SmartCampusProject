"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { queryKeys } from "@/lib/query/keys";
import { classroomService } from "@/services/classroom.service";
import type { ClassroomRequest } from "@/lib/types/classroom.types";

export function useClassrooms() {
  return useQuery({
    queryKey: queryKeys.classrooms.all,
    queryFn: classroomService.getAll,
  });
}

export function useClassroom(id: string) {
  return useQuery({
    queryKey: queryKeys.classrooms.detail(id),
    queryFn: () => classroomService.getById(id),
    enabled: !!id,
  });
}

export function useCreateClassroom() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (data: ClassroomRequest) => classroomService.create(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.classrooms.all });
    },
  });
}

export function useUpdateClassroom() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, data }: { id: string; data: ClassroomRequest }) =>
      classroomService.update(id, data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.classrooms.all });
    },
  });
}

export function useDeleteClassroom() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => classroomService.delete(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: queryKeys.classrooms.all });
    },
  });
}
