package uk.gov.justice.probation.courtcaseservice.controller.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEventType;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HearingDetail {
    private final String hearingId;
    private final String hearingType;
    private final HearingEventType hearingEventType;
    private final String listNo;
    private final LocalDateTime firstCreated;
    private final List<HearingDayDetail> hearingDays;
    private final HearingDefendantDetail hearingDefendant;
}
