package uk.gov.justice.probation.courtcaseservice.controller.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingNoteEntity;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HearingDefendantDetail {
    private final String prepStatus;
    private final Boolean outcomeNotRequired;
    private final HearingOutcomeDetail hearingOutcome;
    private final List<HearingNoteEntity> notes;
    private final List<OffenceDetail> offences;
}
