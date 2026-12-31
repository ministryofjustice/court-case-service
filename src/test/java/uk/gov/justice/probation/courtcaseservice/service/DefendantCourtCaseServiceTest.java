package uk.gov.justice.probation.courtcaseservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.EntityHelper;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.repository.HearingRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefendantCourtCaseServiceTest {

    @Mock
    private DefendantService defendantService;

    @Mock
    private HearingRepository hearingRepository;

    @InjectMocks
    private DefendantCourtCaseService defendantCourtCaseService;

    @Test
    void givenMatchingDefendantHasHearings_whenGetDefendantCourtCases_thenReturnFullCourtCaseGraph() {
        final var defendant = EntityHelper.aDefendantEntity();
        final HearingEntity hearing = EntityHelper.aHearingEntity();

        when(defendantService.getDefendantsByCprIdentifiers("5673424")).thenReturn(List.of(defendant));
        when(hearingRepository.findAllByHearingDefendantsDefendantIdInAndDeletedFalse(List.of(defendant.getDefendantId())))
            .thenReturn(List.of(hearing));

        final var result = defendantCourtCaseService.getDefendantCourtCases("5673424");

        assertThat(result).hasSize(1);
        final var defendantCourtCaseDetail = result.get(0);
        assertThat(defendantCourtCaseDetail.getDefendant()).isEqualTo(defendant);
        assertThat(defendantCourtCaseDetail.getCourtCases()).hasSize(1);

        final var courtCaseDetail = defendantCourtCaseDetail.getCourtCases().get(0);
        assertThat(courtCaseDetail.getCaseId()).isEqualTo(hearing.getCourtCase().getCaseId());
        assertThat(courtCaseDetail.getHearings()).hasSize(1);

        final var hearingDetail = courtCaseDetail.getHearings().get(0);
        assertThat(hearingDetail.getHearingId()).isEqualTo(hearing.getHearingId());
        assertThat(hearingDetail.getHearingDays()).hasSize(1);
        assertThat(hearingDetail.getHearingDefendant()).isNotNull();
        assertThat(hearingDetail.getHearingDefendant().getOffences()).hasSize(1);

        final var offenceDetail = hearingDetail.getHearingDefendant().getOffences().get(0);
        assertThat(offenceDetail.getTitle()).isEqualTo(EntityHelper.OFFENCE_TITLE);
        assertThat(offenceDetail.getJudicialResults()).hasSize(1);
        assertThat(offenceDetail.getJudicialResults().get(0).getLabel()).isEqualTo("label");

        // notes is backed by a lazy Hibernate collection in production; assert it is copied into a plain,
        // fully-materialised list rather than left as the (potentially uninitialized) entity reference
        assertThat(hearingDetail.getHearingDefendant().getNotes()).hasSize(2);
    }

    @Test
    void givenMatchingDefendantHasNoHearings_whenGetDefendantCourtCases_thenReturnEmptyCourtCaseList() {
        final var defendant = EntityHelper.aDefendantEntity();

        when(defendantService.getDefendantsByCprIdentifiers("5673424")).thenReturn(List.of(defendant));
        when(hearingRepository.findAllByHearingDefendantsDefendantIdInAndDeletedFalse(List.of(defendant.getDefendantId())))
            .thenReturn(List.of());

        final var result = defendantCourtCaseService.getDefendantCourtCases("5673424");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getCourtCases()).isEmpty();
    }
}
