package uk.gov.justice.probation.courtcaseservice.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.justice.probation.courtcaseservice.controller.model.CourtCaseDetail;
import uk.gov.justice.probation.courtcaseservice.controller.model.DefendantCourtCaseDetail;
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingDayDetail;
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingDefendantDetail;
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingDetail;
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingOutcomeDetail;
import uk.gov.justice.probation.courtcaseservice.controller.model.JudicialResultDetail;
import uk.gov.justice.probation.courtcaseservice.controller.model.OffenceDetail;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtCaseEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDayEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingNoteEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingOutcomeEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.JudicialResultEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenceEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.repository.HearingRepository;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Looks up a CPR canonical record and, for every local {@link DefendantEntity} that matches the CPR's
 * {@code defendantIds}/{@code cids}, returns the full court case / hearing / offence graph associated with it.
 * <p>
 * A number of the underlying JPA entities use {@code @JsonIgnore} on their collection fields (to avoid runaway
 * serialization of lazily-loaded/bidirectional associations), and {@code HearingOutcomeEntity}/{@code HearingDefendantEntity}
 * reference each other directly, which would otherwise cause infinite recursion if serialized as-is. To expose the
 * full picture safely, the data is copied into a small set of purpose-built, non-cyclic DTOs
 * (see {@code uk.gov.justice.probation.courtcaseservice.controller.model}).
 */
@Service
@Slf4j
@AllArgsConstructor(onConstructor_ = @Autowired)
public class DefendantCourtCaseService {

    private final DefendantService defendantService;
    private final HearingRepository hearingRepository;

    @Transactional(readOnly = true)
    public List<DefendantCourtCaseDetail> getDefendantCourtCases(String id) {
        final List<DefendantEntity> defendants = defendantService.getDefendantsByCprIdentifiers(id);
        return defendants.stream()
            .map(this::toDefendantCourtCaseDetail)
            .toList();
    }

    private DefendantCourtCaseDetail toDefendantCourtCaseDetail(DefendantEntity defendant) {
        final List<HearingEntity> hearings = hearingRepository.findAllByHearingDefendantsDefendantIdInAndDeletedFalse(
            List.of(defendant.getDefendantId()));

        final List<CourtCaseDetail> courtCases = hearings.stream()
            .collect(Collectors.groupingBy(hearing -> hearing.getCourtCase().getCaseId(), LinkedHashMap::new, Collectors.toList()))
            .values()
            .stream()
            .map(hearingsForCase -> toCourtCaseDetail(hearingsForCase, defendant))
            .toList();

        return DefendantCourtCaseDetail.builder()
            .defendant(defendant)
            .courtCases(courtCases)
            .build();
    }

    private CourtCaseDetail toCourtCaseDetail(List<HearingEntity> hearingsForCase, DefendantEntity defendant) {
        final CourtCaseEntity courtCase = hearingsForCase.get(0).getCourtCase();

        return CourtCaseDetail.builder()
            .caseId(courtCase.getCaseId())
            .caseNo(courtCase.getCaseNo())
            .urn(courtCase.getUrn())
            .sourceType(courtCase.getSourceType())
            .hearings(hearingsForCase.stream().map(hearing -> toHearingDetail(hearing, defendant)).toList())
            .build();
    }

    private HearingDetail toHearingDetail(HearingEntity hearing, DefendantEntity defendant) {
        final List<HearingDayDetail> hearingDays = Optional.ofNullable(hearing.getHearingDays())
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toHearingDayDetail)
            .toList();

        final HearingDefendantEntity hearingDefendant = hearing.getHearingDefendant(defendant.getDefendantId());

        return HearingDetail.builder()
            .hearingId(hearing.getHearingId())
            .hearingType(hearing.getHearingType())
            .hearingEventType(hearing.getHearingEventType())
            .listNo(hearing.getListNo())
            .firstCreated(hearing.getFirstCreated())
            .hearingDays(hearingDays)
            .hearingDefendant(hearingDefendant == null ? null : toHearingDefendantDetail(hearingDefendant))
            .build();
    }

    private HearingDayDetail toHearingDayDetail(HearingDayEntity hearingDay) {
        return HearingDayDetail.builder()
            .day(hearingDay.getDay())
            .time(hearingDay.getTime())
            .courtCode(hearingDay.getCourtCode())
            .courtRoom(hearingDay.getCourtRoom())
            .session(hearingDay.getSession())
            .court(hearingDay.getCourt())
            .build();
    }

    private HearingDefendantDetail toHearingDefendantDetail(HearingDefendantEntity hearingDefendant) {
        final List<OffenceDetail> offences = Optional.ofNullable(hearingDefendant.getOffences())
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toOffenceDetail)
            .toList();

        // notes is a lazy collection: merely calling the getter returns the uninitialized Hibernate proxy without
        // triggering a load, so it must be materialised into a plain list here, while the session is still open.
        final List<HearingNoteEntity> notes = Optional.ofNullable(hearingDefendant.getNotes())
            .map(List::copyOf)
            .orElse(Collections.emptyList());

        return HearingDefendantDetail.builder()
            .prepStatus(hearingDefendant.getPrepStatus())
            .outcomeNotRequired(hearingDefendant.getOutcomeNotRequired())
            .hearingOutcome(Optional.ofNullable(hearingDefendant.getHearingOutcome()).map(this::toHearingOutcomeDetail).orElse(null))
            .notes(notes)
            .offences(offences)
            .build();
    }

    private HearingOutcomeDetail toHearingOutcomeDetail(HearingOutcomeEntity hearingOutcome) {
        return HearingOutcomeDetail.builder()
            .outcomeType(hearingOutcome.getOutcomeType())
            .outcomeDate(hearingOutcome.getOutcomeDate())
            .resultedDate(hearingOutcome.getResultedDate())
            .state(hearingOutcome.getState())
            .assignedTo(hearingOutcome.getAssignedTo())
            .legacy(hearingOutcome.isLegacy())
            .assignedToUuid(hearingOutcome.getAssignedToUuid())
            .build();
    }

    private OffenceDetail toOffenceDetail(OffenceEntity offence) {
        final List<JudicialResultDetail> judicialResults = Optional.ofNullable(offence.getJudicialResults())
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toJudicialResultDetail)
            .toList();

        return OffenceDetail.builder()
            .title(offence.getTitle())
            .summary(offence.getSummary())
            .act(offence.getAct())
            .sequence(offence.getSequence())
            .listNo(offence.getListNo())
            .offenceCode(offence.getOffenceCode())
            .plea(offence.getPlea())
            .verdict(offence.getVerdict())
            .judicialResults(judicialResults)
            .build();
    }

    private JudicialResultDetail toJudicialResultDetail(JudicialResultEntity judicialResult) {
        return JudicialResultDetail.builder()
            .label(judicialResult.getLabel())
            .isConvictedResult(judicialResult.isConvictedResult())
            .judicialResultTypeId(judicialResult.getJudicialResultTypeId())
            .resultText(judicialResult.getResultText())
            .build();
    }
}
