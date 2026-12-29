package com.demo.smartcampus.student;

import com.demo.smartcampus.common.util.EmailNormalizer;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.student.StudentImportReport.Change;
import com.demo.smartcampus.student.StudentImportReport.Line;
import com.demo.smartcampus.student.StudentImportReport.Missing;
import com.demo.smartcampus.student.StudentImportReport.NewAccount;
import com.demo.smartcampus.student.StudentImportReport.Result;
import com.demo.smartcampus.student.StudentImportReport.Studies;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Yearly update of students from a file. The file states the new situation, so applying it twice is harmless. */
@Service
@Transactional(readOnly = true)
public class StudentImportService {
    private static final String PASSWORD_CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final int PASSWORD_LENGTH = 14;
    /**
     * Generated passwords are random (about 81 bits), so they do not need a slow hash. The standard cost would take
     * minutes for a whole promotion. The password chosen by the student at first sign-in uses the standard cost.
     */
    private static final PasswordEncoder GENERATED_PASSWORD_ENCODER = new BCryptPasswordEncoder(4);
    private final SecureRandom random = new SecureRandom();
    private final UserRepository users;
    private final StudentService students;

    public StudentImportService(UserRepository users, StudentService students) {
        this.users = users;
        this.students = students;
    }

    private record Planned(Line line, User student, String email) {
    }

    private record Plan(List<Planned> rows, Map<Change, Integer> counts, List<Missing> notInFile) {
        List<Line> lines() {
            return rows.stream().map(Planned::line).toList();
        }
    }

    public StudentImportReport preview(List<StudentImportRow> rows) {
        Plan plan = plan(rows, users.findByRole(UserRole.STUDENT));
        return new StudentImportReport(plan.counts(), plan.lines(), plan.notInFile());
    }

    @Transactional
    public Result apply(List<StudentImportRow> rows, Integer confirmedExpelled) {
        Plan plan = plan(rows, users.findByRoleForUpdate(UserRole.STUDENT));
        int expelled = plan.counts().getOrDefault(Change.EXPELLED, 0);
        if (confirmedExpelled == null || confirmedExpelled != expelled) {
            throw new ReservationConflictException("The file now expels " + expelled + " students; check the changes again");
        }
        List<User> created = new ArrayList<>();
        List<NewAccount> accounts = new ArrayList<>();
        List<UUID> leaving = new ArrayList<>();
        for (Planned row : plan.rows()) {
            Line line = row.line();
            if (line.change() == Change.PROBLEM) {
                continue;
            }
            Studies after = line.after();
            User student = row.student();
            if (student == null) {
                String password = temporaryPassword();
                student = new User(line.fullName(), row.email(), GENERATED_PASSWORD_ENCODER.encode(password), UserRole.STUDENT);
                student.setMustChangePassword(true);
                created.add(student);
                accounts.add(new NewAccount(line.massarCode(), line.fullName(), student.getEmail(), password));
            }
            student.setStudies(line.massarCode(), after.programme(), after.studyYear());
            if (students.changeEnrolment(student, after.enrolment())) {
                leaving.add(student.getId());
            }
        }
        users.saveAll(created);
        users.flush();
        students.releaseReservations(leaving);
        return new Result(plan.counts(), plan.lines().stream().filter(l -> l.change() == Change.PROBLEM).toList(), accounts);
    }

    private Plan plan(List<StudentImportRow> rows, List<User> students) {
        Map<String, User> byCode = new HashMap<>();
        Map<String, User> withoutCode = new HashMap<>();
        for (User student : students) {
            if (student.getMassarCode() == null) {
                withoutCode.put(student.getEmail(), student);
            } else {
                byCode.put(student.getMassarCode(), student);
            }
        }
        Set<String> emails = new HashSet<>(users.findAllEmails());
        Set<String> usedCodes = new HashSet<>();
        List<Planned> planned = new ArrayList<>();
        Set<User> found = new HashSet<>();
        Map<Change, Integer> counts = new EnumMap<>(Change.class);
        for (StudentImportRow row : rows) {
            String code = MassarCode.normalize(row.massarCode());
            String email = EmailNormalizer.normalize(text(row.email()));
            // Accounts created before Massar codes existed are recognised by their email and receive the code.
            User student = byCode.containsKey(code) ? byCode.get(code) : withoutCode.get(email);
            boolean repeated = student != null && !found.add(student);
            Planned result = planRow(row, code, email, student, repeated, usedCodes, emails);
            planned.add(result);
            counts.merge(result.line().change(), 1, Integer::sum);
        }
        List<Missing> missing = students.stream()
                .filter(s -> s.getEnrolment() == Enrolment.ENROLLED && !found.contains(s))
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(s -> new Missing(s.getMassarCode(), s.getFullName(), s.getProgramme(), s.getStudyYear()))
                .toList();
        return new Plan(planned, counts, missing);
    }

    private static Planned planRow(StudentImportRow row, String code, String email, User student,
                                   boolean repeated, Set<String> usedCodes, Set<String> emails) {
        String name = student != null ? student.getFullName() : (text(row.firstName()) + " " + text(row.lastName())).trim();
        Studies before = student == null ? null
                : new Studies(student.getProgramme(), student.getStudyYear(), student.getEnrolment());
        Programme programme = parse(Programme.class, row.programme());
        Enrolment enrolment = parse(Enrolment.class, row.status());
        Integer year = parseYear(row.year());
        boolean leaves = enrolment == Enrolment.GRADUATED || enrolment == Enrolment.EXPELLED;
        String problem = null;
        if (code.isEmpty()) {
            problem = "The Massar code is missing";
        } else if (!MassarCode.isValid(code)) {
            problem = "The Massar code must be one letter and 9 digits";
        } else if (!usedCodes.add(code) || repeated) {
            problem = "This student is already higher in the file";
        } else if (enrolment == null) {
            problem = text(row.status()).isEmpty() ? "The status is missing"
                    : "The status must be enrolled, graduated or expelled";
        } else if (programme == null && !text(row.programme()).isEmpty()) {
            problem = "Programme “" + text(row.programme()) + "” does not exist";
        } else if (programme == null && !leaves) {
            problem = "The programme is missing";
        } else if (!leaves && text(row.year()).isEmpty()) {
            problem = "The year is missing";
        } else if (!leaves && (year == null || !programme.hasYear(year))) {
            problem = programme + " has no year " + text(row.year());
        } else if (student == null) {
            problem = newStudentProblem(row, name, email, leaves, emails);
        }
        if (problem != null) {
            return new Planned(new Line(row.line(), code, name, Change.PROBLEM, before, null, problem), student, email);
        }
        // A student who leaves keeps the last known programme and year.
        Studies after = leaves ? new Studies(before.programme(), before.studyYear(), enrolment) : new Studies(programme, year, enrolment);
        return new Planned(new Line(row.line(), code, name, change(before, after), before, after, null), student, email);
    }

    private static String newStudentProblem(StudentImportRow row, String name, String email, boolean leaves, Set<String> emails) {
        if (leaves) {
            return "No student has this Massar code";
        }
        if (text(row.lastName()).isEmpty() || text(row.firstName()).isEmpty()) {
            return "New student: the first or last name is missing";
        }
        if (name.length() > 100) {
            return "New student: the name is longer than 100 characters";
        }
        if (email.length() > 255 || !email.matches("[^\\s@]+@[^\\s@]+")) {
            return "New student: the email is missing or invalid";
        }
        return emails.add(email) ? null : "New student: this email is already used";
    }

    private static Change change(Studies before, Studies after) {
        if (before == null) {
            return Change.NEW;
        }
        if (after.enrolment() != Enrolment.ENROLLED) {
            return before.enrolment() == after.enrolment() ? Change.UNCHANGED : Change.valueOf(after.enrolment().name());
        }
        if (before.enrolment() != Enrolment.ENROLLED) {
            return Change.RE_ENROLLED;
        }
        if (before.programme() == null) {
            return Change.OTHER_CHANGE;
        }
        if (before.equals(after)) {
            return Change.REPEAT;
        }
        return before.programme().isNextStep(before.studyYear(), after.programme(), after.studyYear())
                ? Change.MOVE_UP : Change.OTHER_CHANGE;
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }

    private static Integer parseYear(String value) {
        String year = text(value);
        return year.matches("[0-9]{1,2}") ? Integer.valueOf(year) : null;
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value) {
        try {
            return Enum.valueOf(type, text(value).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String temporaryPassword() {
        StringBuilder password = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            password.append(PASSWORD_CHARACTERS.charAt(random.nextInt(PASSWORD_CHARACTERS.length())));
        }
        return password.toString();
    }
}
