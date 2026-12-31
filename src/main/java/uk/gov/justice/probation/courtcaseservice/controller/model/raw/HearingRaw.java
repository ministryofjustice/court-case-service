package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEventType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity} (table {@code HEARING}).
 * The {@code courtCase} back-reference on the real entity is intentionally not reproduced here, to avoid
 * re-embedding the {@link CourtCaseRaw} we reached this object from.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class HearingRaw {
    public static final String TABLE = "HEARING";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String hearingId;
    private final String courtCaseId;
    private final HearingEventType hearingEventType;
    private final String hearingType;
    private final String listNo;
    private final LocalDateTime firstCreated;
    private final List<HearingDayRaw> hearingDays;
    private final List<HearingDefendantRaw> hearingDefendants;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
