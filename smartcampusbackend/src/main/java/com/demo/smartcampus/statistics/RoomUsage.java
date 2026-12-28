package com.demo.smartcampus.statistics;

import com.demo.smartcampus.reservation.entity.ReservationType;
import java.util.Map;
import java.util.UUID;

public record RoomUsage(UUID classroomId, String classroomName, double reservedHours,
                        Map<ReservationType, Double> reservedHoursByType) { }
