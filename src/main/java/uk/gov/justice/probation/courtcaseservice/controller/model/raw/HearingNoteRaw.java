package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingNoteEntity} (table
 * {@code HEARING_NOTES}). The {@code hearingDefendant} back-reference on the real entity is {@code @JsonIgnore}'d
 * and is intentionally not reproduced here either, to avoid re-embedding the {@link HearingDefendantRaw} we reached
 * this object from.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class HearingNoteRaw {
    public static final String TABLE = "HEARING_NOTES";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String hearingId;
    private final String createdByUuid;
    private final String note;
    private final String author;
    private final boolean draft;
    private final boolean legacy;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
