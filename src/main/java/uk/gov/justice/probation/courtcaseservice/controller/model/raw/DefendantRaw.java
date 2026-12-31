package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.AddressPropertiesEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantType;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.NamePropertiesEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.PhoneNumberEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.Sex;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity} (table
 * {@code DEFENDANT}). {@code name}, {@code address} and {@code phoneNumber} are reused directly from the real
 * entity: they are {@code jsonb} value columns, not separate tables, and carry no back-references.
 * <p>
 * The {@code hearingDefendants} and {@code caseDefendant} back-references on the real entity are
 * {@code @JsonIgnore}'d and are intentionally not reproduced here either, to avoid re-embedding the
 * {@link HearingDefendantRaw}/case data we reached this object from.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class DefendantRaw {
    public static final String TABLE = "DEFENDANT";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final OffenderRaw offender;
    private final String crn;
    private final String defendantId;
    private final String defendantName;
    private final NamePropertiesEntity name;
    private final DefendantType type;
    private final AddressPropertiesEntity address;
    private final String pnc;
    private final String cro;
    private final LocalDate dateOfBirth;
    private final Sex sex;
    private final String nationality1;
    private final String nationality2;
    private final boolean manualUpdate;
    private final boolean offenderConfirmed;
    private final PhoneNumberEntity phoneNumber;
    private final String personId;
    private final String cprUUID;
    private final String cId;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
