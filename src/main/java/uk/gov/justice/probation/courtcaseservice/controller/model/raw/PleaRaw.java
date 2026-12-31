package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.PleaEntity} (table {@code PLEA}),
 * including its generated primary key and audit columns, which are hidden on the real entity via
 * {@code @JsonIgnore}.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class PleaRaw {
    public static final String TABLE = "PLEA";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String value;
    private final LocalDate date;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
