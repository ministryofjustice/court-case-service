package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenceEntity} (table {@code OFFENCE}).
 * The {@code hearingDefendant} back-reference on the real entity is {@code @JsonIgnore}'d and is intentionally not
 * reproduced here either, to avoid re-embedding the {@link HearingDefendantRaw} we reached this object from.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class OffenceRaw {
    public static final String TABLE = "OFFENCE";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String title;
    private final String summary;
    private final String act;
    private final Integer sequence;
    private final Integer listNo;
    private final String offenceCode;
    private final PleaRaw plea;
    private final VerdictRaw verdict;
    private final List<JudicialResultRaw> judicialResults;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
