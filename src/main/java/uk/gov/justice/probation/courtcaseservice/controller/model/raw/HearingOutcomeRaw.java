package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingOutcomeEntity} (table
 * {@code HEARING_OUTCOME}).
 * <p>
 * The real entity's {@code hearingDefendant} field and {@code HearingDefendantEntity.hearingOutcome} reference each
 * other directly (neither side is {@code @JsonIgnore}'d), which is the one genuine bidirectional cycle in this
 * entity graph. The back-reference is intentionally omitted here to break that cycle; this object is always reached
 * by nesting it under the owning {@link HearingDefendantRaw} in the first place.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class HearingOutcomeRaw {
    public static final String TABLE = "HEARING_OUTCOME";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String outcomeType;
    private final LocalDateTime outcomeDate;
    private final LocalDateTime resultedDate;
    private final String state;
    private final String assignedTo;
    private final boolean legacy;
    private final String assignedToUuid;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
