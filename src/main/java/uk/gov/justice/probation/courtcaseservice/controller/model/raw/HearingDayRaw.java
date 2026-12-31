package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDayEntity} (table
 * {@code HEARING_DAY}). The {@code hearing} back-reference on the real entity is intentionally not reproduced here,
 * to avoid re-embedding the {@link HearingRaw} we reached this object from. {@code CourtSession} is a computed
 * value derived from {@code time} (not an actual column), so it is also intentionally omitted.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class HearingDayRaw {
    public static final String TABLE = "HEARING_DAY";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final LocalDate day;
    private final LocalTime time;
    private final String courtCode;
    private final CourtRaw court;
    private final String courtRoom;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
