package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.JudicialResultEntity} (table
 * {@code JUDICIAL_RESULT}). The {@code offence} back-reference on the real entity is intentionally not reproduced
 * here, to avoid re-embedding the {@link OffenceRaw} we reached this object from.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class JudicialResultRaw {
    public static final String TABLE = "JUDICIAL_RESULT";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String label;
    private final boolean isConvictedResult;
    private final String judicialResultTypeId;
    private final String resultText;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
