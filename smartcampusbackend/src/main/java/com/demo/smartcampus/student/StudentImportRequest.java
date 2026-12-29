package com.demo.smartcampus.student;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** confirmedExpelled is the number of expulsions the administrator checked; it is required to apply the file. */
public record StudentImportRequest(
        @NotEmpty @Size(max = 5000) List<@NotNull @Valid StudentImportRow> rows,
        Integer confirmedExpelled) {
}
