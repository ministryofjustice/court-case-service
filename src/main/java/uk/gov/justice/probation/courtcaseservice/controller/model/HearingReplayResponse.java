package uk.gov.justice.probation.courtcaseservice.controller.model;

import lombok.Builder;

import java.time.LocalDate;

@Builder
public record HearingReplayResponse(
    String courtId,
    LocalDate dateFrom,
    LocalDate dateTo,
    int hearingsFound,
    int commonPlatformEventsReplayed,
    int libraEventsReplayed,
    int totalEventsReplayed,
    int hearingsSkipped
) {
}
