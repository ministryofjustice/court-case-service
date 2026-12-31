package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDefendantEntity} (table
 * {@code HEARING_DEFENDANT}). The {@code hearing} back-reference on the real entity is intentionally not reproduced
 * here, to avoid re-embedding the {@link HearingRaw} we reached this object from.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class HearingDefendantRaw {
    public static final String TABLE = "HEARING_DEFENDANT";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String defendantId;
    private final DefendantRaw defendant;
    private final String prepStatus;
    private final List<OffenceRaw> offences;
    private final List<HearingNoteRaw> notes;
    private final HearingOutcomeRaw hearingOutcome;
    private final Boolean outcomeNotRequired;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
