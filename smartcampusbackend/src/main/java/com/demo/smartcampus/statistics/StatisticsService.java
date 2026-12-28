package com.demo.smartcampus.statistics;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.entity.ReservationType;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Room usage over a period, from approved reservations (timetable, bookings, meetings and events).
 * Hours outside the period are not counted.
 */
@Service
@Transactional(readOnly = true)
public class StatisticsService {
    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    private static final int MAX_DAYS = 366;
    private final StatisticsRepository reservations;
    private final ClassroomRepository classrooms;

    public StatisticsService(StatisticsRepository reservations, ClassroomRepository classrooms) {
        this.reservations = reservations;
        this.classrooms = classrooms;
    }

    public UsageReport rooms(LocalDate fromDate, LocalDate toDate) {
        LocalDate to = toDate == null ? LocalDate.now(ZONE) : toDate;
        LocalDate from = fromDate == null ? to.minusDays(30) : fromDate;
        if (!to.isAfter(from) || ChronoUnit.DAYS.between(from, to) > MAX_DAYS) {
            throw new IllegalArgumentException("The period must end after it starts and last at most 366 days");
        }
        Instant start = from.atStartOfDay(ZONE).toInstant();
        Instant end = to.atStartOfDay(ZONE).toInstant();
        List<Reservation> found = reservations.findByStatusAndStartTimeLessThanAndEndTimeGreaterThan(
                ReservationStatus.APPROVED, end, start);

        Map<UUID, List<Reservation>> byRoom = new HashMap<>();
        found.forEach(r -> byRoom.computeIfAbsent(r.getClassroom().getId(), id -> new ArrayList<>()).add(r));
        List<RoomUsage> rooms = classrooms.findAll().stream()
                .sorted(Comparator.comparing(Classroom::getName, String.CASE_INSENSITIVE_ORDER))
                .map(room -> usage(room, byRoom.getOrDefault(room.getId(), List.of()), start, end))
                .toList();
        List<RoomUsage> leastUsed = rooms.stream().sorted(Comparator.comparingDouble(RoomUsage::reservedHours)).limit(5).toList();
        return new UsageReport(from, to, rooms, busiestHours(found, start, end), leastUsed);
    }

    public String roomsCsv(LocalDate from, LocalDate to) {
        UsageReport report = rooms(from, to);
        StringBuilder csv = new StringBuilder("classroom,reserved_hours");
        for (ReservationType type : ReservationType.values()) {
            csv.append(",reserved_hours_").append(type.name().toLowerCase(Locale.ROOT));
        }
        csv.append('\n');
        for (RoomUsage room : report.rooms()) {
            csv.append(csvText(room.classroomName())).append(',').append(room.reservedHours());
            for (ReservationType type : ReservationType.values()) {
                csv.append(',').append(room.reservedHoursByType().getOrDefault(type, 0.0));
            }
            csv.append('\n');
        }
        return csv.toString();
    }

    private static RoomUsage usage(Classroom room, List<Reservation> list, Instant start, Instant end) {
        double reserved = 0;
        Map<ReservationType, Double> byType = new EnumMap<>(ReservationType.class);
        for (Reservation r : list) {
            double hours = hours(r, start, end);
            reserved += hours;
            byType.merge(r.getReservationType(), hours, Double::sum);
        }
        byType.replaceAll((type, hours) -> round(hours));
        return new RoomUsage(room.getId(), room.getName(), round(reserved), byType);
    }

    private static List<HourUsage> busiestHours(List<Reservation> list, Instant start, Instant end) {
        Map<String, Double> minutes = new HashMap<>();
        for (Reservation r : list) {
            ZonedDateTime cursor = max(r.getStartTime(), start).atZone(ZONE);
            ZonedDateTime stop = min(r.getEndTime(), end).atZone(ZONE);
            while (cursor.isBefore(stop)) {
                ZonedDateTime nextHour = cursor.truncatedTo(ChronoUnit.HOURS).plusHours(1);
                ZonedDateTime sliceEnd = nextHour.isBefore(stop) ? nextHour : stop;
                minutes.merge(cursor.getDayOfWeek() + "@" + cursor.getHour(),
                        (double) Duration.between(cursor, sliceEnd).toMinutes(), Double::sum);
                cursor = sliceEnd;
            }
        }
        return minutes.entrySet().stream()
                .map(e -> new HourUsage(DayOfWeek.valueOf(e.getKey().split("@")[0]),
                        Integer.parseInt(e.getKey().split("@")[1]), round(e.getValue() / 60)))
                .sorted(Comparator.comparingDouble(HourUsage::reservedHours).reversed()
                        .thenComparing(HourUsage::dayOfWeek).thenComparingInt(HourUsage::hour))
                .limit(10)
                .toList();
    }

    private static double hours(Reservation r, Instant start, Instant end) {
        Instant from = max(r.getStartTime(), start);
        Instant to = min(r.getEndTime(), end);
        return to.isAfter(from) ? Duration.between(from, to).toMinutes() / 60.0 : 0;
    }

    private static Instant max(Instant a, Instant b) { return a.isAfter(b) ? a : b; }

    private static Instant min(Instant a, Instant b) { return a.isBefore(b) ? a : b; }

    private static double round(double value) { return Math.round(value * 100) / 100.0; }

    private static String csvText(String value) {
        String safe = value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")
                ? "'" + value : value;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
