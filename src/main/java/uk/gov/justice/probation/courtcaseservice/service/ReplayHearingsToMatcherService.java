package uk.gov.justice.probation.courtcaseservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import uk.gov.justice.hmpps.sqs.HmppsQueue;
import uk.gov.justice.hmpps.sqs.HmppsQueueService;
import uk.gov.justice.probation.courtcaseservice.controller.exceptions.ConflictingInputException;
import uk.gov.justice.probation.courtcaseservice.controller.model.Defendant;
import uk.gov.justice.probation.courtcaseservice.controller.model.ExtendedHearingRequestResponse;
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingReplayResponse;
import uk.gov.justice.probation.courtcaseservice.controller.model.JudicialResult;
import uk.gov.justice.probation.courtcaseservice.controller.model.OffenceRequestResponse;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantType;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.NamePropertiesEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.SourceType;
import uk.gov.justice.probation.courtcaseservice.jpa.repository.HearingRepository;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReplayHearingsToMatcherService {

    private static final String MATCHER_QUEUE_ID = "courtcasesqueue";
    private static final String COMMON_PLATFORM_EVENT_TYPE = "commonplatform.case.received";
    private static final String LIBRA_EVENT_TYPE = "libra.case.received";
    private static final String COMMON_PLATFORM_MESSAGE_TYPE = "COMMON_PLATFORM_HEARING";
    private static final String LIBRA_MESSAGE_TYPE = "LIBRA_COURT_CASE";
    private static final String DEFAULT_HEARING_EVENT_TYPE = "ConfirmedOrUpdated";
    private static final DateTimeFormatter CP_SITTING_DAY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    private static final DateTimeFormatter LIBRA_DOB_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final HearingRepository hearingRepository;
    private final HmppsQueueService hmppsQueueService;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public HearingReplayResponse replayHearings(String courtId, LocalDate dateFrom, LocalDate dateTo) {
        validateDates(dateFrom, dateTo);
        final var queue = getMatcherQueue();
        final var hearings = hearingRepository.findDistinctByCourtCodeAndHearingDayBetween(courtId, dateFrom, dateTo);

        final var commonPlatformCount = new AtomicInteger(0);
        final var libraCount = new AtomicInteger(0);

        final var skippedCount = new AtomicInteger(0);

        hearings.forEach(hearingEntity -> {
            try {
                replayReconstructedEvents(queue, ExtendedHearingRequestResponse.of(hearingEntity), commonPlatformCount, libraCount);
            } catch (NullPointerException | IndexOutOfBoundsException e) {
                skippedCount.incrementAndGet();
                log.error("Skipping replay of hearing {} (caseId {}) due to missing data: {}",
                    hearingEntity.getHearingId(), hearingEntity.getCaseId(), e.toString(), e);
            }
        });

        return HearingReplayResponse.builder()
            .courtId(courtId)
            .dateFrom(dateFrom)
            .dateTo(dateTo)
            .hearingsFound(hearings.size())
            .commonPlatformEventsReplayed(commonPlatformCount.get())
            .libraEventsReplayed(libraCount.get())
            .totalEventsReplayed(commonPlatformCount.get() + libraCount.get())
            .hearingsSkipped(skippedCount.get())
            .build();
    }

    private void replayReconstructedEvents(
        HmppsQueue queue,
        ExtendedHearingRequestResponse hearing,
        AtomicInteger commonPlatformCount,
        AtomicInteger libraCount
    ) {
        if (SourceType.LIBRA.name().equals(hearing.getSource())) {
            hearing.getDefendants().forEach(defendant -> {
                final var message = buildLibraEnvelope(hearing, defendant);
                sendMessage(queue, message);
                libraCount.incrementAndGet();
            });
        } else {
            final var message = buildCommonPlatformEnvelope(hearing);
            sendMessage(queue, message);
            commonPlatformCount.incrementAndGet();
        }
    }

    private void sendMessage(HmppsQueue queue, String message) {
        final var request = SendMessageRequest.builder()
            .queueUrl(queue.getQueueUrl())
            .messageBody(message)
            .build();
        queue.getSqsClient().sendMessage(request);
    }

    private String buildCommonPlatformEnvelope(ExtendedHearingRequestResponse hearing) {
        final var hearingDay = hearing.getHearingDays().get(0);
        final var prosecutionCase = new LinkedHashMap<String, Object>();
        prosecutionCase.put("id", hearing.getCaseId());
        prosecutionCase.put("defendants", hearing.getDefendants().stream().map(defendant -> toCommonPlatformDefendant(defendant, hearing.getCaseId())).toList());
        prosecutionCase.put("prosecutionCaseIdentifier", Map.of(
            "caseURN", Optional.ofNullable(hearing.getUrn()).filter(value -> !value.isBlank()).orElse(hearing.getCaseId())
        ));
        if (hearing.getCaseMarkers() != null) {
            prosecutionCase.put("caseMarkers", hearing.getCaseMarkers().stream().map(caseMarker -> Map.of(
                "markerTypeDescription", caseMarker.getMarkerTypeDescription()
            )).toList());
        }

        final var hearingPayload = new LinkedHashMap<String, Object>();
        hearingPayload.put("id", hearing.getHearingId());
        hearingPayload.put("jurisdictionType", "CROWN");
        hearingPayload.put("courtCentre", Map.of(
            "id", deterministicId("court-centre", hearing.getHearingId(), hearingDay.getCourtCode()),
            "roomId", deterministicId("room", hearing.getHearingId(), hearingDay.getCourtRoom()),
            "roomName", hearingDay.getCourtRoom(),
            "code", normaliseCourtCentreCode(hearingDay.getCourtCode())
        ));
        hearingPayload.put("hearingDays", IntStream.range(0, hearing.getHearingDays().size())
            .mapToObj(index -> {
                final var day = hearing.getHearingDays().get(index);
                final var sittingDay = day.getSessionStartTime()
                    .atOffset(ZoneOffset.UTC)
                    .format(CP_SITTING_DAY_FORMAT);
                return Map.of(
                    "listedDurationMinutes", 0,
                    "listingSequence", index,
                    "sittingDay", sittingDay
                );
            }).toList());
        hearingPayload.put("prosecutionCases", List.of(prosecutionCase));
        if (hearing.getHearingType() != null) {
            hearingPayload.put("type", Map.of("description", hearing.getHearingType()));
        }

        final var payload = new LinkedHashMap<String, Object>();
        payload.put("hearing", hearingPayload);
        return buildSnsEnvelope(payload, COMMON_PLATFORM_EVENT_TYPE, COMMON_PLATFORM_MESSAGE_TYPE, resolveHearingEventType(hearing));
    }

    private Map<String, Object> toCommonPlatformDefendant(Defendant defendant, String caseId) {
        final var result = new LinkedHashMap<String, Object>();
        result.put("id", defendant.getDefendantId());
        result.put("prosecutionCaseId", caseId);
        result.put("offences", buildCommonPlatformOffences(defendant));
        result.put("isYouth", false);

        if (defendant.getPnc() != null) {
            result.put("pncId", defendant.getPnc());
        }
        if (defendant.getCro() != null) {
            result.put("croNumber", defendant.getCro());
        }
        if (defendant.getCId() != null) {
            result.put("cId", defendant.getCId());
        }

        if (DefendantType.ORGANISATION.equals(defendant.getType())) {
            result.put("legalEntityDefendant", Map.of(
                "organisation", Map.of("name", organisationNameFrom(defendant.getName()))
            ));
        } else {
            result.put("personDefendant", Map.of(
                "personDetails", buildPersonDetails(defendant)
            ));
        }
        return result;
    }

    private List<Map<String, Object>> buildCommonPlatformOffences(Defendant defendant) {
        final var offences = Optional.ofNullable(defendant.getOffences()).orElse(List.of());
        final var mapped = new ArrayList<Map<String, Object>>();
        for (int index = 0; index < offences.size(); index++) {
            final var offence = offences.get(index);
            final var offenceMap = new LinkedHashMap<String, Object>();
            offenceMap.put("id", deterministicId("offence", defendant.getDefendantId(), String.valueOf(index)));
            offenceMap.put("offenceLegislation", offence.getAct());
            offenceMap.put("offenceTitle", Optional.ofNullable(offence.getOffenceTitle()).filter(value -> !value.isBlank()).orElse("UNKNOWN"));
            offenceMap.put("wording", Optional.ofNullable(offence.getOffenceSummary()).filter(value -> !value.isBlank()).orElse("UNKNOWN"));
            offenceMap.put("listingNumber", Optional.ofNullable(offence.getListNo()).orElse(index + 1));
            if (offence.getOffenceCode() != null) {
                offenceMap.put("offenceCode", offence.getOffenceCode());
            }
            if (offence.getPlea() != null) {
                final var plea = new LinkedHashMap<String, Object>();
                plea.put("pleaValue", offence.getPlea().getPleaValue());
                plea.put("pleaDate", offence.getPlea().getPleaDate());
                offenceMap.put("plea", plea);
            }
            if (offence.getVerdict() != null && offence.getVerdict().getVerdictType() != null) {
                final var verdictType = new LinkedHashMap<String, Object>();
                verdictType.put("description", offence.getVerdict().getVerdictType().getDescription());
                final var verdict = new LinkedHashMap<String, Object>();
                verdict.put("verdictType", verdictType);
                verdict.put("verdictDate", offence.getVerdict().getDate());
                offenceMap.put("verdict", verdict);
            }
            if (offence.getJudicialResults() != null) {
                offenceMap.put("judicialResults", offence.getJudicialResults().stream().map(this::toCommonPlatformJudicialResult).toList());
            }
            mapped.add(offenceMap);
        }
        return mapped;
    }

    private Map<String, Object> toCommonPlatformJudicialResult(JudicialResult judicialResult) {
        final var result = new LinkedHashMap<String, Object>();
        result.put("judicialResultTypeId", judicialResult.getJudicialResultTypeId());
        result.put("label", judicialResult.getLabel());
        result.put("resultText", judicialResult.getResultText());
        result.put("isConvictedResult", judicialResult.isConvictedResult());
        return result;
    }

    private Map<String, Object> buildPersonDetails(Defendant defendant) {
        final var personDetails = new LinkedHashMap<String, Object>();
        final var name = defendant.getName();
        personDetails.put("title", Optional.ofNullable(name).map(NamePropertiesEntity::getTitle).orElse(null));
        personDetails.put("firstName", Optional.ofNullable(name).map(NamePropertiesEntity::getForename1).orElse(null));
        personDetails.put("middleName", Optional.ofNullable(name).map(NamePropertiesEntity::getForename2).orElse(null));
        personDetails.put("lastName", safeLastName(name));
        personDetails.put("dateOfBirth", defendant.getDateOfBirth());
        personDetails.put("gender", Optional.ofNullable(defendant.getSex()).orElse("N"));
        if (defendant.getAddress() != null) {
            final var address = new LinkedHashMap<String, Object>();
            address.put("address1", Optional.ofNullable(defendant.getAddress().getLine1()).filter(line -> !line.isBlank()).orElse("UNKNOWN"));
            address.put("address2", defendant.getAddress().getLine2());
            address.put("address3", defendant.getAddress().getLine3());
            address.put("address4", defendant.getAddress().getLine4());
            address.put("address5", defendant.getAddress().getLine5());
            address.put("postcode", defendant.getAddress().getPostcode());
            personDetails.put("address", address);
        }
        if (defendant.getPhoneNumber() != null) {
            final var contact = new LinkedHashMap<String, Object>();
            contact.put("home", defendant.getPhoneNumber().getHome());
            contact.put("work", defendant.getPhoneNumber().getWork());
            contact.put("mobile", defendant.getPhoneNumber().getMobile());
            personDetails.put("contact", contact);
        }
        return personDetails;
    }

    private String buildLibraEnvelope(ExtendedHearingRequestResponse hearing, Defendant defendant) {
        final var hearingDay = hearing.getHearingDays().get(0);
        final var payload = new LinkedHashMap<String, Object>();
        payload.put("caseNo", hearing.getCaseNo());
        payload.put("urn", hearing.getUrn());
        payload.put("name", defendant.getName());
        payload.put("defendantName", Optional.ofNullable(defendant.getName()).map(NamePropertiesEntity::getFullName).orElse("UNKNOWN"));
        payload.put("defendantType", toLibraDefendantType(defendant.getType()));
        payload.put("defendantSex", Optional.ofNullable(defendant.getSex()).orElse("N"));
        payload.put("defendantDob", Optional.ofNullable(defendant.getDateOfBirth()).map(LIBRA_DOB_FORMAT::format).orElse(null));
        payload.put("defendantAddress", Optional.ofNullable(defendant.getAddress()).map(address -> {
            final var mappedAddress = new LinkedHashMap<String, Object>();
            mappedAddress.put("line1", address.getLine1());
            mappedAddress.put("line2", address.getLine2());
            mappedAddress.put("line3", address.getLine3());
            mappedAddress.put("line4", address.getLine4());
            mappedAddress.put("line5", address.getLine5());
            mappedAddress.put("pcode", address.getPostcode());
            return mappedAddress;
        }).orElse(null));
        payload.put("cro", defendant.getCro());
        payload.put("pnc", defendant.getPnc());
        payload.put("listNo", hearing.getListNo());
        payload.put("offences", buildLibraOffences(defendant));
        payload.put("courtCode", hearingDay.getCourtCode());
        payload.put("courtRoom", hearingDay.getCourtRoom());
        payload.put("sessionStartTime", hearingDay.getSessionStartTime());
        payload.put("cId", defendant.getCId());

        return buildSnsEnvelope(payload, LIBRA_EVENT_TYPE, LIBRA_MESSAGE_TYPE, resolveHearingEventType(hearing));
    }

    private List<Map<String, Object>> buildLibraOffences(Defendant defendant) {
        final var offences = Optional.ofNullable(defendant.getOffences()).orElse(List.of());
        final var mapped = new ArrayList<Map<String, Object>>();
        for (int index = 0; index < offences.size(); index++) {
            final var offence = offences.get(index);
            final var offenceMap = new LinkedHashMap<String, Object>();
            offenceMap.put("seq", index);
            offenceMap.put("summary", offence.getOffenceSummary());
            offenceMap.put("title", offence.getOffenceTitle());
            offenceMap.put("act", offence.getAct());
            offenceMap.put("code", offence.getOffenceCode());
            mapped.add(offenceMap);
        }
        return mapped;
    }

    private String buildSnsEnvelope(
        Map<String, Object> payload,
        String eventType,
        String messageType,
        String hearingEventType
    ) {
        try {
            final var now = OffsetDateTime.now(ZoneOffset.UTC).toString();
            final var payloadAsJson = objectMapper.writeValueAsString(payload);
            final var envelope = new LinkedHashMap<String, Object>();
            envelope.put("Type", "Notification");
            envelope.put("MessageId", UUID.randomUUID().toString());
            envelope.put("TopicArn", "reconstructed-by-court-case-service");
            envelope.put("Message", payloadAsJson);
            envelope.put("Timestamp", now);
            envelope.put("MessageAttributes", Map.of(
                "eventType", stringMessageAttribute(eventType),
                "messageType", stringMessageAttribute(messageType),
                "hearingEventType", stringMessageAttribute(hearingEventType)
            ));
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialise reconstructed hearing event", e);
        }
    }

    private Map<String, String> stringMessageAttribute(String value) {
        return Map.of(
            "Type", "String",
            "Value", value
        );
    }

    private void validateDates(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom.isAfter(dateTo)) {
            throw new ConflictingInputException(String.format("dateFrom '%s' must be on or before dateTo '%s'", dateFrom, dateTo));
        }
    }

    private HmppsQueue getMatcherQueue() {
        return Optional.ofNullable(hmppsQueueService.findByQueueId(MATCHER_QUEUE_ID))
            .orElseThrow(() -> new IllegalStateException(
                "Fatal error: The courtcasesqueue queue does not exist. The environment configuration may be faulty."
            ));
    }

    private String resolveHearingEventType(ExtendedHearingRequestResponse hearing) {
        return Optional.ofNullable(hearing.getHearingEventType())
            .filter(value -> !value.isBlank())
            .orElse(DEFAULT_HEARING_EVENT_TYPE);
    }

    private String organisationNameFrom(NamePropertiesEntity name) {
        return Optional.ofNullable(name)
            .map(NamePropertiesEntity::getFullName)
            .filter(value -> !value.isBlank())
            .orElse("UNKNOWN");
    }

    private String safeLastName(NamePropertiesEntity name) {
        return Optional.ofNullable(name)
            .map(NamePropertiesEntity::getSurname)
            .filter(value -> !value.isBlank())
            .orElse("UNKNOWN");
    }

    private String normaliseCourtCentreCode(String courtCode) {
        if (courtCode == null || courtCode.isBlank()) {
            return "UNK00";
        }
        if (courtCode.length() >= 5) {
            return courtCode;
        }
        return (courtCode + "XXXXX").substring(0, 5);
    }

    private String toLibraDefendantType(DefendantType type) {
        if (Objects.equals(type, DefendantType.ORGANISATION)) {
            return "O";
        }
        return "P";
    }

    private String deterministicId(String prefix, String part1, String part2) {
        final var raw = String.format("%s|%s|%s", prefix, Optional.ofNullable(part1).orElse(""), Optional.ofNullable(part2).orElse(""));
        return UUID.nameUUIDFromBytes(raw.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
