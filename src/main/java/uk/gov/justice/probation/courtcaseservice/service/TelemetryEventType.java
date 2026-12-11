package uk.gov.justice.probation.courtcaseservice.service;

public enum TelemetryEventType {
    COURT_CASE_UPDATED("PiCCourtCaseUpdated"),
    COURT_CASE_CREATED("PiCCourtCaseCreated"),
    COURT_CASE_DELETED("PiCCourtCaseDeleted"),
    MATCH_CONFIRMED("PiCMatchConfirmed"),
    MATCH_REJECTED("PiCMatchRejected"),
    DEFENDANT_LINKED("PiCDefendantLinked"),
    ENRICHMENT_RESULT_AUTOMATIC_DEFENDANT_LINKED("PiCEnrichmentResultAutomaticDefendantLinked"),
    ENRICHMENT_RESULT_POSSIBLE_MATCHES_ADDED("PiCEnrichmentResultPossibleMatchesAdded"),
    DEFENDANT_UNLINKED("PiCDefendantUnlinked"),
    GRACEFUL_DEGRADE("PiCGracefulDegrade"),
    CASE_COMMENT_ADDED("PicCourtCaseCommentAdded"),
    CASE_COMMENT_DELETED("PicCourtCaseCommentDeleted"),
    HEARING_NOTE_ADDED("PicHearingNoteCreated"),
    HEARING_NOTE_UPDATED("PicHearingNoteUpdated"),
    HEARING_NOTE_DELETED("PicHearingNoteDeleted"),
    HEARING_OUTCOME_CREATED("PicHearingOutcomeCreated"),
    HEARING_OUTCOME_UPDATED("PicHearingOutcomeUpdated"),
    CASE_RESULT_CREATED("PicCaseResultCreated"),
    CASE_RESULT_UPDATED("PicCaseResultUpdated"),
    OFFENDER_PROBATION_STATUS_UPDATED("PiCOffenderProbationStatusUpdated"),
    OFFENDER_PROBATION_STATUS_NOT_UPDATED("PiCOffenderProbationStatusNotUpdated"),
    PIC_NEW_ENGAGEMENT_DEFENDANT_LINKED("PiCNewEngagementDefendantLinked"),
    PIC_MOVE_UN_RESULTED_CASES_TO_OUTCOMES_WORKFLOW("PiCMoveUnResultedCasesToOutcomesWorkflow"),
    PIC_RESULT_OUTCOME_NOT_ASSIGNED_TO_CURRENT_USER("PiCResultOutcomeNotAssignedToCurrent_User"),
    PIC_DELETE_HEARING("PiCDeleteHearing");

    final String eventName;

    TelemetryEventType(String eventName) {
        this.eventName = eventName;
    }
}
