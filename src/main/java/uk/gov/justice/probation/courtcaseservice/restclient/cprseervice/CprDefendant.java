package uk.gov.justice.probation.courtcaseservice.restclient.cprseervice;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode
public class CprDefendant {
    private String cprUUID;
    private String firstName;
    private String middleNames;
    private String lastName;
    private String dateOfBirth;
    private CprTitle title;
    private String masterDefendantId;
    private CprSex sex;
    private CprReligion religion;
    private CprEthnicity ethnicity;
    private List<CprAlias> aliases;
    private List<CprNationality> nationalities;
    private List<CprAddress> addresses;
    private CprIdentifier identifiers;

}
