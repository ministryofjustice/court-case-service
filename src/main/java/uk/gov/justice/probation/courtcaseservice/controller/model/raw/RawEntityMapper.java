package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderEntity;

import java.util.Optional;

/**
 * Shared mapping of {@link DefendantEntity}/{@link OffenderEntity} onto their {@code raw} DTO mirrors
 * ({@link DefendantRaw}/{@link OffenderRaw}), reused by every endpoint that needs an entity/table-aligned
 * representation of a defendant (e.g. {@code GET /defendant/raw} and {@code GET /defendant/court-cases/raw}).
 */
public final class RawEntityMapper {

    private RawEntityMapper() {
    }

    public static DefendantRaw toDefendantRaw(DefendantEntity defendant) {
        return DefendantRaw.builder()
            .id(defendant.getId())
            .offender(Optional.ofNullable(defendant.getOffender()).map(RawEntityMapper::toOffenderRaw).orElse(null))
            .crn(defendant.getCrn())
            .defendantId(defendant.getDefendantId())
            .defendantName(defendant.getDefendantName())
            .name(defendant.getName())
            .type(defendant.getType())
            .address(defendant.getAddress())
            .pnc(defendant.getPnc())
            .cro(defendant.getCro())
            .dateOfBirth(defendant.getDateOfBirth())
            .sex(defendant.getSex())
            .nationality1(defendant.getNationality1())
            .nationality2(defendant.getNationality2())
            .manualUpdate(defendant.isManualUpdate())
            .offenderConfirmed(defendant.isOffenderConfirmed())
            .phoneNumber(defendant.getPhoneNumber())
            .personId(defendant.getPersonId())
            .cprUUID(defendant.getCprUUID())
            .cId(defendant.getCId())
            .created(defendant.getCreated())
            .lastUpdated(defendant.getLastUpdated())
            .createdBy(defendant.getCreatedBy())
            .lastUpdatedBy(defendant.getLastUpdatedBy())
            .deleted(defendant.isDeleted())
            .version(defendant.getVersion())
            .build();
    }

    public static OffenderRaw toOffenderRaw(OffenderEntity offender) {
        return OffenderRaw.builder()
            .id(offender.getId())
            .crn(offender.getCrn())
            .pnc(offender.getPnc())
            .cro(offender.getCro())
            .probationStatus(offender.getProbationStatus())
            .awaitingPsr(offender.getAwaitingPsr())
            .breach(offender.isBreach())
            .preSentenceActivity(offender.isPreSentenceActivity())
            .suspendedSentenceOrder(offender.isSuspendedSentenceOrder())
            .previouslyKnownTerminationDate(offender.getPreviouslyKnownTerminationDate())
            .created(offender.getCreated())
            .lastUpdated(offender.getLastUpdated())
            .createdBy(offender.getCreatedBy())
            .lastUpdatedBy(offender.getLastUpdatedBy())
            .deleted(offender.isDeleted())
            .version(offender.getVersion())
            .build();
    }
}
