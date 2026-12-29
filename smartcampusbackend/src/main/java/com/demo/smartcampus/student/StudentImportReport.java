package com.demo.smartcampus.student;

import java.util.List;
import java.util.Map;

public record StudentImportReport(Map<Change, Integer> counts, List<Line> lines, List<Missing> notInFile) {

    public enum Change {
        NEW, MOVE_UP, REPEAT, OTHER_CHANGE, RE_ENROLLED, GRADUATED, EXPELLED, UNCHANGED, PROBLEM
    }

    public record Studies(Programme programme, Integer studyYear, Enrolment enrolment) {
    }

    public record Line(int line, String massarCode, String fullName, Change change, Studies before, Studies after, String problem) {
    }

    /** An enrolled student who is absent from the file and stays unchanged. */
    public record Missing(String massarCode, String fullName, Programme programme, Integer studyYear) {
    }

    public record NewAccount(String massarCode, String fullName, String email, String temporaryPassword) {
    }

    /** Temporary passwords are returned once and cannot be read again. */
    public record Result(Map<Change, Integer> counts, List<Line> skipped, List<NewAccount> newAccounts) {
    }
}
