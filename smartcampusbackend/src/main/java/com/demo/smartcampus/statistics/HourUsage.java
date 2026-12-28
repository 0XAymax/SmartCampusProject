package com.demo.smartcampus.statistics;

import java.time.DayOfWeek;

public record HourUsage(DayOfWeek dayOfWeek, int hour, double reservedHours) { }
