package uk.gov.justice.probation.courtcaseservice.controller.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HearingOutcomeDetail {
    private final String outcomeType;
    private final LocalDateTime outcomeDate;
    private final LocalDateTime resultedDate;
    private final String state;
    private final String assignedTo;
    private final boolean legacy;
    private final String assignedToUuid;
}
