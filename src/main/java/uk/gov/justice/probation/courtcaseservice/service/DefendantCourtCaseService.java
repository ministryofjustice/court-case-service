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
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.CourtCaseRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.CourtRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.DefendantCourtCaseRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.DefendantRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.HearingDayRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.HearingDefendantRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.HearingNoteRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.HearingOutcomeRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.HearingRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.JudicialResultRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.OffenceRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.PleaRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.RawEntityMapper;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.VerdictRaw;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtCaseEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDayEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingNoteEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingOutcomeEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.JudicialResultEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenceEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.PleaEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.VerdictEntity;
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

    /**
     * Same lookup as {@link #getDefendantCourtCases(String)}, but the response graph is mapped onto the
     * {@code uk.gov.justice.probation.courtcaseservice.controller.model.raw} DTOs instead: a 1:1 mirror of every
     * backing JPA entity/table, including primary keys and audit columns, with every column present even when
     * {@code null}.
     */
    @Transactional(readOnly = true)
    public List<DefendantCourtCaseRaw> getDefendantCourtCasesRaw(String id) {
        final List<DefendantEntity> defendants = defendantService.getDefendantsByCprIdentifiers(id);
        return defendants.stream()
            .map(this::toDefendantCourtCaseRaw)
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

    private DefendantCourtCaseRaw toDefendantCourtCaseRaw(DefendantEntity defendant) {
        final List<HearingEntity> hearings = hearingRepository.findAllByHearingDefendantsDefendantIdInAndDeletedFalse(
            List.of(defendant.getDefendantId()));

        final List<CourtCaseRaw> courtCases = hearings.stream()
            .collect(Collectors.groupingBy(hearing -> hearing.getCourtCase().getCaseId(), LinkedHashMap::new, Collectors.toList()))
            .values()
            .stream()
            .map(this::toCourtCaseRaw)
            .toList();

        return DefendantCourtCaseRaw.builder()
            .defendantId(defendant.getDefendantId())
            .courtCases(courtCases)
            .build();
    }

    private CourtCaseRaw toCourtCaseRaw(List<HearingEntity> hearingsForCase) {
        final CourtCaseEntity courtCase = hearingsForCase.get(0).getCourtCase();

        return CourtCaseRaw.builder()
            .id(courtCase.getId())
            .caseId(courtCase.getCaseId())
            .caseNo(courtCase.getCaseNo())
            .urn(courtCase.getUrn())
            .sourceType(courtCase.getSourceType())
            .hearings(hearingsForCase.stream().map(this::toHearingRaw).toList())
            .created(courtCase.getCreated())
            .lastUpdated(courtCase.getLastUpdated())
            .createdBy(courtCase.getCreatedBy())
            .lastUpdatedBy(courtCase.getLastUpdatedBy())
            .deleted(courtCase.isDeleted())
            .version(courtCase.getVersion())
            .build();
    }

    private HearingRaw toHearingRaw(HearingEntity hearing) {
        final List<HearingDayRaw> hearingDays = Optional.ofNullable(hearing.getHearingDays())
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toHearingDayRaw)
            .toList();

        // hearingDefendants is a lazily-loaded, @JsonIgnore'd collection on the real entity: mapping it here via
        // stream().map() (rather than assigning the raw collection reference) forces Hibernate to initialise it
        // while the transactional session is still open, mirroring the fix applied to `notes` below.
        final List<HearingDefendantRaw> hearingDefendants = Optional.ofNullable(hearing.getHearingDefendants())
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toHearingDefendantRaw)
            .toList();

        return HearingRaw.builder()
            .id(hearing.getId())
            .hearingId(hearing.getHearingId())
            .courtCaseId(hearing.getCourtCaseId())
            .hearingEventType(hearing.getHearingEventType())
            .hearingType(hearing.getHearingType())
            .listNo(hearing.getListNo())
            .firstCreated(hearing.getFirstCreated())
            .hearingDays(hearingDays)
            .hearingDefendants(hearingDefendants)
            .created(hearing.getCreated())
            .lastUpdated(hearing.getLastUpdated())
            .createdBy(hearing.getCreatedBy())
            .lastUpdatedBy(hearing.getLastUpdatedBy())
            .deleted(hearing.isDeleted())
            .version(hearing.getVersion())
            .build();
    }

    private HearingDayRaw toHearingDayRaw(HearingDayEntity hearingDay) {
        return HearingDayRaw.builder()
            .id(hearingDay.getId())
            .day(hearingDay.getDay())
            .time(hearingDay.getTime())
            .courtCode(hearingDay.getCourtCode())
            .court(Optional.ofNullable(hearingDay.getCourt()).map(this::toCourtRaw).orElse(null))
            .courtRoom(hearingDay.getCourtRoom())
            .created(hearingDay.getCreated())
            .lastUpdated(hearingDay.getLastUpdated())
            .createdBy(hearingDay.getCreatedBy())
            .lastUpdatedBy(hearingDay.getLastUpdatedBy())
            .deleted(hearingDay.isDeleted())
            .version(hearingDay.getVersion())
            .build();
    }

    private CourtRaw toCourtRaw(CourtEntity court) {
        return CourtRaw.builder()
            .id(court.getId())
            .name(court.getName())
            .courtCode(court.getCourtCode())
            .created(court.getCreated())
            .lastUpdated(court.getLastUpdated())
            .createdBy(court.getCreatedBy())
            .lastUpdatedBy(court.getLastUpdatedBy())
            .deleted(court.isDeleted())
            .version(court.getVersion())
            .build();
    }

    private HearingDefendantRaw toHearingDefendantRaw(HearingDefendantEntity hearingDefendant) {
        final List<OffenceRaw> offences = Optional.ofNullable(hearingDefendant.getOffences())
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toOffenceRaw)
            .toList();

        // notes is a lazy collection: merely calling the getter returns the uninitialized Hibernate proxy without
        // triggering a load, so it must be materialised into a plain list here, while the session is still open.
        final List<HearingNoteRaw> notes = Optional.ofNullable(hearingDefendant.getNotes())
            .map(List::copyOf)
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toHearingNoteRaw)
            .toList();

        return HearingDefendantRaw.builder()
            .id(hearingDefendant.getId())
            .defendantId(hearingDefendant.getDefendantId())
            .defendant(RawEntityMapper.toDefendantRaw(hearingDefendant.getDefendant()))
            .prepStatus(hearingDefendant.getPrepStatus())
            .offences(offences)
            .notes(notes)
            .hearingOutcome(Optional.ofNullable(hearingDefendant.getHearingOutcome()).map(this::toHearingOutcomeRaw).orElse(null))
            .outcomeNotRequired(hearingDefendant.getOutcomeNotRequired())
            .created(hearingDefendant.getCreated())
            .lastUpdated(hearingDefendant.getLastUpdated())
            .createdBy(hearingDefendant.getCreatedBy())
            .lastUpdatedBy(hearingDefendant.getLastUpdatedBy())
            .deleted(hearingDefendant.isDeleted())
            .version(hearingDefendant.getVersion())
            .build();
    }

    private HearingNoteRaw toHearingNoteRaw(HearingNoteEntity note) {
        return HearingNoteRaw.builder()
            .id(note.getId())
            .hearingId(note.getHearingId())
            .createdByUuid(note.getCreatedByUuid())
            .note(note.getNote())
            .author(note.getAuthor())
            .draft(note.isDraft())
            .legacy(note.isLegacy())
            .created(note.getCreated())
            .lastUpdated(note.getLastUpdated())
            .createdBy(note.getCreatedBy())
            .lastUpdatedBy(note.getLastUpdatedBy())
            .deleted(note.isDeleted())
            .version(note.getVersion())
            .build();
    }

    private HearingOutcomeRaw toHearingOutcomeRaw(HearingOutcomeEntity hearingOutcome) {
        return HearingOutcomeRaw.builder()
            .id(hearingOutcome.getId())
            .outcomeType(hearingOutcome.getOutcomeType())
            .outcomeDate(hearingOutcome.getOutcomeDate())
            .resultedDate(hearingOutcome.getResultedDate())
            .state(hearingOutcome.getState())
            .assignedTo(hearingOutcome.getAssignedTo())
            .legacy(hearingOutcome.isLegacy())
            .assignedToUuid(hearingOutcome.getAssignedToUuid())
            .created(hearingOutcome.getCreated())
            .lastUpdated(hearingOutcome.getLastUpdated())
            .createdBy(hearingOutcome.getCreatedBy())
            .lastUpdatedBy(hearingOutcome.getLastUpdatedBy())
            .deleted(hearingOutcome.isDeleted())
            .version(hearingOutcome.getVersion())
            .build();
    }

    private OffenceRaw toOffenceRaw(OffenceEntity offence) {
        final List<JudicialResultRaw> judicialResults = Optional.ofNullable(offence.getJudicialResults())
            .orElse(Collections.emptyList())
            .stream()
            .map(this::toJudicialResultRaw)
            .toList();

        return OffenceRaw.builder()
            .id(offence.getId())
            .title(offence.getTitle())
            .summary(offence.getSummary())
            .act(offence.getAct())
            .sequence(offence.getSequence())
            .listNo(offence.getListNo())
            .offenceCode(offence.getOffenceCode())
            .plea(Optional.ofNullable(offence.getPlea()).map(this::toPleaRaw).orElse(null))
            .verdict(Optional.ofNullable(offence.getVerdict()).map(this::toVerdictRaw).orElse(null))
            .judicialResults(judicialResults)
            .created(offence.getCreated())
            .lastUpdated(offence.getLastUpdated())
            .createdBy(offence.getCreatedBy())
            .lastUpdatedBy(offence.getLastUpdatedBy())
            .deleted(offence.isDeleted())
            .version(offence.getVersion())
            .build();
    }

    private PleaRaw toPleaRaw(PleaEntity plea) {
        return PleaRaw.builder()
            .id(plea.getId())
            .value(plea.getValue())
            .date(plea.getDate())
            .created(plea.getCreated())
            .lastUpdated(plea.getLastUpdated())
            .createdBy(plea.getCreatedBy())
            .lastUpdatedBy(plea.getLastUpdatedBy())
            .deleted(plea.isDeleted())
            .version(plea.getVersion())
            .build();
    }

    private VerdictRaw toVerdictRaw(VerdictEntity verdict) {
        return VerdictRaw.builder()
            .id(verdict.getId())
            .typeDescription(verdict.getTypeDescription())
            .date(verdict.getDate())
            .created(verdict.getCreated())
            .lastUpdated(verdict.getLastUpdated())
            .createdBy(verdict.getCreatedBy())
            .lastUpdatedBy(verdict.getLastUpdatedBy())
            .deleted(verdict.isDeleted())
            .version(verdict.getVersion())
            .build();
    }

    private JudicialResultRaw toJudicialResultRaw(JudicialResultEntity judicialResult) {
        return JudicialResultRaw.builder()
            .id(judicialResult.getId())
            .label(judicialResult.getLabel())
            .isConvictedResult(judicialResult.isConvictedResult())
            .judicialResultTypeId(judicialResult.getJudicialResultTypeId())
            .resultText(judicialResult.getResultText())
            .created(judicialResult.getCreated())
            .lastUpdated(judicialResult.getLastUpdated())
            .createdBy(judicialResult.getCreatedBy())
            .lastUpdatedBy(judicialResult.getLastUpdatedBy())
            .deleted(judicialResult.isDeleted())
            .version(judicialResult.getVersion())
            .build();
    }
}
