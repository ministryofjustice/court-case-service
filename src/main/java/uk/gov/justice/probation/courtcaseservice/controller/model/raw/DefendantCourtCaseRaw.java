package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Root response object for {@code GET /defendant/court-cases/raw}. Unlike
 * {@code uk.gov.justice.probation.courtcaseservice.controller.model.DefendantCourtCaseDetail}, every nested object
 * in this graph is a 1:1 mirror of its backing JPA entity/database table (same field names as the entity, including
 * the primary key and audit columns), with every column present even when its value is {@code null}, and each
 * object additionally carries a {@code table} field naming the database table it was read from.
 * <p>
 * {@code defendantId} identifies which matched defendant this entry is for; the full {@link DefendantRaw} record
 * is available (nested under its correct table relationship) within {@code courtCases[].hearings[].hearingDefendants[].defendant},
 * so it is intentionally not duplicated at this top level.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class DefendantCourtCaseRaw {
    private final String defendantId;
    private final List<CourtCaseRaw> courtCases;
}
