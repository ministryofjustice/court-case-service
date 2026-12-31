package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.SourceType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtCaseEntity} (table
 * {@code COURT_CASE}). {@code caseComments}, {@code caseMarkers} and {@code caseDefendants} are out of scope for
 * this endpoint (same scope as the DTO-mapped {@code /defendant/court-cases} endpoint) and so are intentionally
 * not reproduced here.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class CourtCaseRaw {
    public static final String TABLE = "COURT_CASE";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String caseId;
    private final String caseNo;
    private final String urn;
    private final SourceType sourceType;
    private final List<HearingRaw> hearings;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
