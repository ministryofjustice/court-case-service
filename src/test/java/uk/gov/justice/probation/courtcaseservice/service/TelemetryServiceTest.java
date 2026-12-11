package uk.gov.justice.probation.courtcaseservice.service;

import com.microsoft.applicationinsights.TelemetryClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.justice.probation.courtcaseservice.application.ClientDetails;
import uk.gov.justice.probation.courtcaseservice.jpa.dto.HearingCourtCaseDTO;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CaseCommentEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtCaseEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.EntityHelper;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.GroupedOffenderMatchesEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDayEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingNoteEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderMatchEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderProbationStatus;
import uk.gov.justice.probation.courtcaseservice.restclient.exception.OffenderNotFoundException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.justice.probation.courtcaseservice.jpa.entity.EntityHelper.COURT_CODE;
import static uk.gov.justice.probation.courtcaseservice.jpa.entity.EntityHelper.anOffender;
import static uk.gov.justice.probation.courtcaseservice.jpa.entity.SourceType.LIBRA;

@ExtendWith(MockitoExtension.class)
class TelemetryServiceTest {
    public static final String CASE_ID = "1234567890";
    public static final String HEARING_ID = "0987654321";
    private static final String CRN = "CRN";
    private static final String PNC = "PNC";
    private static final String DEFENDANT_ID = "DEFENDANT_ID";

    @Mock
    private TelemetryClient telemetryClient;
    @Mock
    private ClientDetails clientDetails;
    @Mock
    private HearingDayEntity firstHearing;
    @Mock
    private HearingDayEntity secondHearing;

    @Captor
    private ArgumentCaptor<Map<String, String>> properties;
    @Captor
    private ArgumentCaptor<Map<String, Double>> metricsCaptor;

    @InjectMocks
    private TelemetryService service;

    @Test
    void trackEnrichmentDefendantLinkedEventIncludesAvailableIdentifiers() {
        service.trackEnrichmentDefendantLinkedEvent(DEFENDANT_ID, "cid", List.of("B01", "B02"));
        verify(telemetryClient).trackEvent("PiCEnrichmentResultAutomaticDefendantLinked",
            Map.of("cId", "cid", "courtCodes", "B01,B02"), Collections.emptyMap());
    }

    @Test
    void trackEnrichmentDefendantLinkedEventOmitsMissingCid() {
        service.trackEnrichmentDefendantLinkedEvent(DEFENDANT_ID, null, List.of());
        verify(telemetryClient).trackEvent("PiCEnrichmentResultAutomaticDefendantLinked",
            Map.of("defendantId", DEFENDANT_ID), Collections.emptyMap());
    }

    @Test
    void trackEnrichmentPossibleMatchesAddedEventIncludesAvailableIdentifiersAndCourts() {
        service.trackEnrichmentPossibleMatchesAddedEvent(DEFENDANT_ID, "cid", List.of("B01", "B02"));
        verify(telemetryClient).trackEvent("PiCEnrichmentResultPossibleMatchesAdded",
            Map.of("cId", "cid", "courtCodes", "B01,B02"), Collections.emptyMap());
    }

    @Test
    void trackEnrichmentPossibleMatchesAddedEventUsesDefendantIdWhenCidMissing() {
        service.trackEnrichmentPossibleMatchesAddedEvent(DEFENDANT_ID, null, List.of("B01"));
        verify(telemetryClient).trackEvent("PiCEnrichmentResultPossibleMatchesAdded",
            Map.of("defendantId", DEFENDANT_ID, "courtCodes", "B01"), Collections.emptyMap());
    }

    @Test
    void trackEnrichmentDefendantLinkedEventUsesDefendantIdWhenCidBlank() {
        service.trackEnrichmentDefendantLinkedEvent(DEFENDANT_ID, " ", List.of());
        verify(telemetryClient).trackEvent("PiCEnrichmentResultAutomaticDefendantLinked",
            Map.of("defendantId", DEFENDANT_ID), Collections.emptyMap());
    }

    @Test
    void givenUserDetailsAvailable_whenTrackMatchEvent_thenAddAllProperties() {
        when(clientDetails.getUsername()).thenReturn("Arthur");
        when(clientDetails.getClientId()).thenReturn("Van der Linde");

        var match = OffenderMatchEntity.builder()
                .group(GroupedOffenderMatchesEntity.builder()
                        .offenderMatches(Arrays.asList(
                                OffenderMatchEntity.builder().build(),
                                OffenderMatchEntity.builder().build(),
                                OffenderMatchEntity.builder().build()))
                        .build())
                .pnc(PNC)
                .crn(CRN)
                .build();

        service.trackMatchEvent(TelemetryEventType.MATCH_CONFIRMED, match, buildHearing(), DEFENDANT_ID);

        verify(telemetryClient).trackEvent(eq("PiCMatchConfirmed"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties.size()).isEqualTo(9);
        assertThat(properties.get("defendantId")).isEqualTo(DEFENDANT_ID);
        assertThat(properties.get("caseId")).isEqualTo(CASE_ID);
        assertThat(properties.get("hearingId")).isEqualTo(HEARING_ID);
        assertThat(properties.get("pnc")).isEqualTo(PNC);
        assertThat(properties.get("crn")).isEqualTo(CRN);
        assertThat(properties.get("matches")).isEqualTo("3");
        assertThat(properties.get("username")).isEqualTo("Arthur");
        assertThat(properties.get("clientId")).isEqualTo("Van der Linde");
        assertThat(properties.get("source")).isEqualTo("LIBRA");

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void givenUserDetailsAvailable_whenTrackCourtCaseEvent_thenAddAllProperties() {
        when(clientDetails.getUsername()).thenReturn("Arthur");
        when(clientDetails.getClientId()).thenReturn("Van der Linde");
        when(firstHearing.loggableString()).thenReturn("first-hearing-description");
        when(secondHearing.loggableString()).thenReturn("second-hearing-description");

        var courtCase = buildHearing();

        service.trackCourtCaseEvent(TelemetryEventType.COURT_CASE_CREATED, courtCase);

        verify(telemetryClient).trackEvent(eq("PiCCourtCaseCreated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(6);
        assertThat(properties.get("caseId")).isEqualTo(CASE_ID);
        assertThat(properties.get("hearingId")).isEqualTo(HEARING_ID);
        assertThat(properties.get("hearings")).isEqualTo("first-hearing-description,second-hearing-description");
        assertThat(properties.get("username")).isEqualTo("Arthur");
        assertThat(properties.get("clientId")).isEqualTo("Van der Linde");
        assertThat(properties.get("source")).isEqualTo("LIBRA");

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void givenNullProperties_whenTrackCourtCaseEvent_thenExcludeUserProperties() {
        var courtCase = buildHearing();
        when(firstHearing.loggableString()).thenReturn("first-hearing-description");
        when(secondHearing.loggableString()).thenReturn("second-hearing-description");

        service.trackCourtCaseEvent(TelemetryEventType.COURT_CASE_CREATED, courtCase);

        verify(telemetryClient).trackEvent(eq("PiCCourtCaseCreated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(4);
        assertThat(properties.get("caseId")).isEqualTo(CASE_ID);
        assertThat(properties.get("hearings")).isEqualTo("first-hearing-description,second-hearing-description");
        assertThat(properties.get("source")).isEqualTo("LIBRA");

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void givenAllValuesAreNull_whenTrackCourtCaseEvent_thenNoPropertiesReturned() {
        var courtCase = HearingEntity.builder()
            .courtCase(CourtCaseEntity.builder().build())
            .build();

        service.trackCourtCaseEvent(TelemetryEventType.COURT_CASE_CREATED, courtCase);

        verify(telemetryClient).trackEvent(eq("PiCCourtCaseCreated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties.size()).isEqualTo(0);

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void whenTrackApplicationDegradationEvent_thenCallService() {

        var e = new OffenderNotFoundException(CRN);

        service.trackApplicationDegradationEvent("desc", e, CRN);

        var properties = Map.of("description", "desc", "crn", CRN, "cause", "Offender with CRN 'CRN' not found");

        verify(telemetryClient).trackEvent(TelemetryEventType.GRACEFUL_DEGRADE.eventName, properties, Collections.emptyMap());
    }

    @Test
    void whenTrackDefendantEvent_thenCallService() {

        var defendant = HearingDefendantEntity.builder()
                .defendant(DefendantEntity.builder()
                        .pnc(PNC)
                        .defendantId(DEFENDANT_ID)
                        .offender(anOffender(CRN))
                        .build())
                .build();

        service.trackCourtCaseDefendantEvent(TelemetryEventType.DEFENDANT_LINKED, defendant, "caseId");

        var properties = Map.of("crn", CRN, "pnc", PNC, "caseId", "caseId", "defendantId", DEFENDANT_ID);

        verify(telemetryClient).trackEvent(TelemetryEventType.DEFENDANT_LINKED.eventName, properties, Collections.emptyMap());
    }

    @Test
    void givenNoOffender_whenTrackDefendantEvent_thenCallService() {

        var defendant = HearingDefendantEntity.builder()
                .defendant(DefendantEntity.builder()
                        .defendantId(DEFENDANT_ID)
                        .pnc(PNC)
                        .build())
                .build();

        service.trackCourtCaseDefendantEvent(TelemetryEventType.DEFENDANT_UNLINKED, defendant, "caseId");

        var properties = Map.of("caseId", "caseId", "defendantId", DEFENDANT_ID, "pnc", PNC);

        verify(telemetryClient).trackEvent(TelemetryEventType.DEFENDANT_UNLINKED.eventName, properties, Collections.emptyMap());
    }

    @Test
    void giveCaseComment_whenTrackCourtCaseCommentEvent_thenEmitTelemetryEvent() {
        String createdByUuid = "created-uuid";
        LocalDateTime now = LocalDateTime.now();
        String createdBy = "created-user-name";
        String testDefendantId = "test-defendant-id";
        var courtCase = CaseCommentEntity.builder()
            .caseId(CASE_ID)
            .createdByUuid(createdByUuid)
            .defendantId(testDefendantId)
            .created(now)
            .createdBy(createdBy)
            .id(1234L)
            .build();

        service.trackCourtCaseCommentEvent(TelemetryEventType.CASE_COMMENT_ADDED, courtCase);

        verify(telemetryClient).trackEvent(eq("PicCourtCaseCommentAdded"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(6);
        assertThat(properties.get("caseId")).isEqualTo(CASE_ID);
        assertThat(properties.get("defendantId")).isEqualTo(testDefendantId);
        assertThat(properties.get("createdByUuid")).isEqualTo(createdByUuid);
        assertThat(properties.get("commentId")).isEqualTo("1234");
        assertThat(properties.get("createdDateTime")).isEqualTo(now.toString());
        assertThat(properties.get("username")).isEqualTo(createdBy);

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void giveHearingNote_whenTrackCreateHearingNoteEvent_thenEmitTelemetryEvent() {
        String createdByUuid = "created-uuid";
        LocalDateTime now = LocalDateTime.now();
        String createdBy = "created-user-name";
        var hearingNoteEntity = HearingNoteEntity.builder()
            .hearingId(HEARING_ID)
            .hearingDefendant(HearingDefendantEntity.builder().defendantId(EntityHelper.DEFENDANT_ID).build())
            .createdByUuid(createdByUuid)
            .created(now)
            .createdBy(createdBy)
            .id(1234L)
            .build();

        service.trackCreateHearingNoteEvent(hearingNoteEntity);

        verify(telemetryClient).trackEvent(eq("PicHearingNoteCreated"), properties.capture(), metricsCaptor.capture());

        assertHearingNoteEvent(createdByUuid, now, createdBy);
    }

    @Test
    void giveHearingNote_whenTrackDeleteHearingNoteEvent_thenEmitTelemetryEvent() {
        String createdByUuid = "created-uuid";
        LocalDateTime now = LocalDateTime.now();
        String createdBy = "created-user-name";
        HearingNoteEntity hearingNoteEntity = HearingNoteEntity.builder()
            .hearingId(HEARING_ID)
            .hearingDefendant(HearingDefendantEntity.builder().defendantId(EntityHelper.DEFENDANT_ID).build())
            .createdByUuid(createdByUuid)
            .created(now)
            .createdBy(createdBy)
            .id(1234L)
            .build();

        service.trackDeleteHearingNoteEvent(hearingNoteEntity);

        verify(telemetryClient).trackEvent(eq("PicHearingNoteDeleted"), properties.capture(), metricsCaptor.capture());

        assertHearingNoteEvent(createdByUuid, now, createdBy);
    }

    @Test
    void giveHearingNote_whenTrackUpdateHearingNoteEvent_thenEmitTelemetryEvent() {
        String createdByUuid = "created-uuid";
        LocalDateTime now = LocalDateTime.now();
        String createdBy = "created-user-name";
        var hearingNoteEntity = HearingNoteEntity.builder()
            .hearingId(HEARING_ID)
            .hearingDefendant(HearingDefendantEntity.builder().defendantId(EntityHelper.DEFENDANT_ID).build())
            .createdByUuid(createdByUuid)
            .created(now)
            .createdBy(createdBy)
            .id(1234L)
            .build();

        service.trackUpdateHearingNoteEvent(hearingNoteEntity);

        verify(telemetryClient).trackEvent(eq("PicHearingNoteUpdated"), properties.capture(), metricsCaptor.capture());

        assertHearingNoteEvent(createdByUuid, now, createdBy);
    }

    private void assertHearingNoteEvent(String createdByUuid, LocalDateTime now, String createdBy) {
        var properties = this.properties.getValue();
        assertThat(properties).hasSize(6);
        assertThat(properties).containsEntry("hearingId", HEARING_ID);
        assertThat(properties).containsEntry("defendantId", EntityHelper.DEFENDANT_ID);
        assertThat(properties).containsEntry("createdByUuid", createdByUuid);
        assertThat(properties).containsEntry("noteId", "1234");
        assertThat(properties).containsEntry("createdDateTime", now.toString());
        assertThat(properties).containsEntry("username", createdBy);

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void giveOffenderProbationStatusUpdate_whenTrackOffenderProbationStatusUpdateEvent_thenEmitTelemetryEvent() {

        var date = LocalDate.now();

        var offenderEntity = OffenderEntity.builder()
                .crn(CRN)
                .probationStatus(OffenderProbationStatus.CURRENT)
                .previouslyKnownTerminationDate(date)
                .breach(true)
                .awaitingPsr(true)
                .preSentenceActivity(true)
                .build();

        service.trackOffenderProbationStatusUpdateEvent(offenderEntity);

        verify(telemetryClient).trackEvent(eq("PiCOffenderProbationStatusUpdated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(6);
        assertThat(properties.get("crn")).isEqualTo(CRN);
        assertThat(properties.get("status")).isEqualTo(OffenderProbationStatus.CURRENT.getName());
        assertThat(properties.get("previouslyKnownTerminationDate")).isEqualTo(date.toString());
        assertThat(properties.get("inBreach")).isEqualTo(Boolean.TRUE.toString());
        assertThat(properties.get("preSentenceActivity")).isEqualTo(Boolean.TRUE.toString());
        assertThat(properties.get("awaitingPsr")).isEqualTo(Boolean.TRUE.toString());

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void giveDefendant_whenTrackPiCNewEngagementDefendantLinkedEvent_thenEmitTelemetryEvent() {

        var defendantEntity = DefendantEntity.builder()
                .defendantId(DEFENDANT_ID)
                .offender(OffenderEntity.builder().crn(CRN).build())
                .pnc(PNC)
                .build();

        service.trackPiCNewEngagementDefendantLinkedEvent(defendantEntity);

        verify(telemetryClient).trackEvent(eq("PiCNewEngagementDefendantLinked"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(3);
        assertThat(properties.get("crn")).isEqualTo(CRN);
        assertThat(properties.get("pnc")).isEqualTo(PNC);
        assertThat(properties.get("defendantId")).isEqualTo(DEFENDANT_ID);

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void giveHearingCourtCaseDTO_whenTrackDeleteHearingEvent_thenEmitTelemetryEvent() {

        var hearingCourtCaseDTO = HearingCourtCaseDTO.builder().hearingId(HEARING_ID).caseId(CASE_ID).build();

        service.trackDeleteHearingEvent(TelemetryEventType.PIC_DELETE_HEARING, hearingCourtCaseDTO, true);

        verify(telemetryClient).trackEvent(eq("PiCDeleteHearing"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(3);
        assertThat(properties.get("caseId")).isEqualTo(CASE_ID);
        assertThat(properties.get("hearingId")).isEqualTo(HEARING_ID);
        assertThat(properties.get("deleteHearingIsEnabled")).isEqualTo("true");

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void givenUserDetailsAvailable_whenTrackCreateHearingOutcomeEvent_thenEmitTelemetryEventWithAllProperties() {
        when(clientDetails.getUsername()).thenReturn("Arthur");
        when(clientDetails.getClientId()).thenReturn("Van der Linde");

        var hearingEntity = buildHearing();
        var hearingOutcomeType = HearingOutcomeType.ADJOURNED;
        var userUuid = "user-uuid";
        var userId = "user-id";
        var userName = "user-name";
        var authSource = "auth-source";

        service.trackCreateHearingOutcomeEvent(hearingEntity, COURT_CODE, DEFENDANT_ID, hearingOutcomeType, userUuid, userId, userName, authSource);

        verify(telemetryClient).trackEvent(eq("PicHearingOutcomeCreated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(11);
        assertThat(properties.get("courtCode")).isEqualTo(COURT_CODE);
        assertThat(properties.get("hearingId")).isEqualTo(HEARING_ID);
        assertThat(properties.get("defendantId")).isEqualTo(DEFENDANT_ID);
        assertThat(properties.get("hearingOutcomeType")).isEqualTo("ADJOURNED");
        assertThat(properties.get("createdDateTime")).isEqualTo("2023-01-01T12:00");
        assertThat(properties.get("userUuid")).isEqualTo(userUuid);
        assertThat(properties.get("userId")).isEqualTo(userId);
        assertThat(properties.get("userName")).isEqualTo(userName);
        assertThat(properties.get("authSource")).isEqualTo(authSource);
        assertThat(properties.get("username")).isEqualTo("Arthur");
        assertThat(properties.get("clientId")).isEqualTo("Van der Linde");

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void givenUserDetailsAvailable_whenTrackUpdateHearingOutcomeEvent_thenEmitTelemetryEventWithAllProperties() {
        when(clientDetails.getUsername()).thenReturn("Arthur");
        when(clientDetails.getClientId()).thenReturn("Van der Linde");

        var hearingEntity = buildHearing();
        var hearingOutcomeType = HearingOutcomeType.REPORT_REQUESTED;
        var userUuid = "user-uuid";
        var userId = "user-id";
        var userName = "user-name";
        var authSource = "auth-source";

        service.trackUpdateHearingOutcomeEvent(hearingEntity, COURT_CODE, DEFENDANT_ID, hearingOutcomeType, userUuid, userId, userName, authSource);

        verify(telemetryClient).trackEvent(eq("PicHearingOutcomeUpdated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(11);
        assertThat(properties.get("courtCode")).isEqualTo(COURT_CODE);
        assertThat(properties.get("hearingId")).isEqualTo(HEARING_ID);
        assertThat(properties.get("defendantId")).isEqualTo(DEFENDANT_ID);
        assertThat(properties.get("hearingOutcomeType")).isEqualTo("REPORT_REQUESTED");
        assertThat(properties.get("createdDateTime")).isEqualTo("2023-01-01T12:00");
        assertThat(properties.get("userUuid")).isEqualTo(userUuid);
        assertThat(properties.get("userId")).isEqualTo(userId);
        assertThat(properties.get("userName")).isEqualTo(userName);
        assertThat(properties.get("authSource")).isEqualTo(authSource);
        assertThat(properties.get("username")).isEqualTo("Arthur");
        assertThat(properties.get("clientId")).isEqualTo("Van der Linde");

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void givenNullUserDetails_whenTrackCreateHearingOutcomeEvent_thenEmitTelemetryEventWithoutUserProperties() {
        var hearingEntity = buildHearing();
        var hearingOutcomeType = HearingOutcomeType.ADJOURNED;
        var userUuid = "user-uuid";
        var userId = "user-id";
        var userName = "user-name";
        var authSource = "auth-source";

        service.trackCreateHearingOutcomeEvent(hearingEntity, COURT_CODE, DEFENDANT_ID, hearingOutcomeType, userUuid, userId, userName, authSource);

        verify(telemetryClient).trackEvent(eq("PicHearingOutcomeCreated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(9);
        assertThat(properties.get("courtCode")).isEqualTo(COURT_CODE);
        assertThat(properties.get("hearingId")).isEqualTo(HEARING_ID);
        assertThat(properties.get("defendantId")).isEqualTo(DEFENDANT_ID);
        assertThat(properties.get("hearingOutcomeType")).isEqualTo("ADJOURNED");
        assertThat(properties.get("createdDateTime")).isEqualTo("2023-01-01T12:00");
        assertThat(properties.get("userUuid")).isEqualTo(userUuid);
        assertThat(properties.get("userId")).isEqualTo(userId);
        assertThat(properties.get("userName")).isEqualTo(userName);
        assertThat(properties.get("authSource")).isEqualTo(authSource);
        assertThat(properties).doesNotContainKey("username");
        assertThat(properties).doesNotContainKey("clientId");

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    @Test
    void whenTrackCreateCaseResultEvent_thenEmitTelemetryEventWithAllProperties() {
        var courtCode = "court-code";
        var hearingId = "hearing-id";
        var defendantId = "defendant-id";
        var userUuid = "user-uuid";
        var assignedUuid = "assigned-uuid";
        var userId = "user-id";
        var userName = "user-name";
        var authSource = "auth-source";

        service.trackCreateCaseResultEvent(courtCode, hearingId, defendantId, userUuid, assignedUuid, userId, userName, authSource);

        verify(telemetryClient).trackEvent(eq("PicCaseResultCreated"), properties.capture(), metricsCaptor.capture());

        var properties = this.properties.getValue();
        assertThat(properties).hasSize(8);
        assertThat(properties.get("courtCode")).isEqualTo(courtCode);
        assertThat(properties.get("hearingId")).isEqualTo(hearingId);
        assertThat(properties.get("defendantId")).isEqualTo(defendantId);
        assertThat(properties.get("userUuid")).isEqualTo(userUuid);
        assertThat(properties.get("assignedUuid")).isEqualTo(assignedUuid);
        assertThat(properties.get("userId")).isEqualTo(userId);
        assertThat(properties.get("userName")).isEqualTo(userName);
        assertThat(properties.get("authSource")).isEqualTo(authSource);

        assertThat(metricsCaptor.getValue()).isEmpty();
    }

    private HearingEntity buildHearing() {
        return HearingEntity.builder()
                .hearingId(HEARING_ID)
                .created(LocalDateTime.of(2023, 1, 1, 12, 0))
                .courtCase(CourtCaseEntity.builder()
                        .caseId(CASE_ID)
                        .sourceType(LIBRA)
                        .build())
                .hearingDays(List.of(
                        firstHearing,
                        secondHearing
                ))
                .build();
    }
}
