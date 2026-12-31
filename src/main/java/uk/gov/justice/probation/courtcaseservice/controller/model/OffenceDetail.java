package uk.gov.justice.probation.courtcaseservice.controller.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.PleaEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.VerdictEntity;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OffenceDetail {
    private final String title;
    private final String summary;
    private final String act;
    private final Integer sequence;
    private final Integer listNo;
    private final String offenceCode;
    private final PleaEntity plea;
    private final VerdictEntity verdict;
    private final List<JudicialResultDetail> judicialResults;
}
