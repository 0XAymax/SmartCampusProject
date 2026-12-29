package com.demo.smartcampus.student;

import jakarta.validation.constraints.Size;

/** One line of the file as typed. Values are text so that a wrong one is reported instead of rejecting the whole file. */
public record StudentImportRow(
        int line,
        @Size(max = 500) String massarCode,
        @Size(max = 500) String lastName,
        @Size(max = 500) String firstName,
        @Size(max = 500) String email,
        @Size(max = 500) String programme,
        @Size(max = 500) String year,
        @Size(max = 500) String status) {
}
