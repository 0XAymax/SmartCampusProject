package com.demo.smartcampus.statistics;

import java.time.LocalDate;
import java.util.List;

public record UsageReport(LocalDate from, LocalDate to, List<RoomUsage> rooms, List<HourUsage> busiestHours,
                          List<RoomUsage> leastUsedRooms) { }
