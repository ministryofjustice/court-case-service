package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderProbationStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderEntity} (table {@code OFFENDER}).
 * The {@code defendants} back-reference on the real entity is {@code @JsonIgnore}'d and is intentionally not
 * reproduced here either, since it would just re-embed the {@link DefendantRaw} we reached this object from.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class OffenderRaw {
    public static final String TABLE = "OFFENDER";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String crn;
    private final String pnc;
    private final String cro;
    private final OffenderProbationStatus probationStatus;
    private final Boolean awaitingPsr;
    private final boolean breach;
    private final boolean preSentenceActivity;
    private final boolean suspendedSentenceOrder;
    private final LocalDate previouslyKnownTerminationDate;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
