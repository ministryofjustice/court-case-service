package uk.gov.justice.probation.courtcaseservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.repository.DefendantRepositoryFacade;
import uk.gov.justice.probation.courtcaseservice.restclient.cprseervice.CprDefendant;
import uk.gov.justice.probation.courtcaseservice.restclient.cprseervice.CprIdentifier;
import uk.gov.justice.probation.courtcaseservice.service.exceptions.EntityNotFoundException;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefendantServiceTest {

    @Mock
    private CprService cprService;

    @Mock
    private DefendantRepositoryFacade defendantRepositoryFacade;

    @InjectMocks
    private DefendantService defendantService;

    @Test
    void givenCprRecordHasDefendantIdsAndCids_whenGetDefendantsByCprIdentifiers_thenLookUpByBoth() {
        final var identifiers = CprIdentifier.builder()
            .defendantIds(List.of("f8dcce1d-a794-47cb-956a-94c052fc4ef3", "8bf38ea5-6d9a-41d3-bd10-80caef047c2f"))
            .cids(List.of("5673424"))
            .build();
        final var cprDefendant = CprDefendant.builder().identifiers(identifiers).build();
        final var expectedDefendants = List.of(mock(DefendantEntity.class));

        when(cprService.getCprDefendant("5673424")).thenReturn(Mono.just(cprDefendant));
        when(defendantRepositoryFacade.findAllByDefendantIdInOrCIdIn(
            identifiers.getDefendantIds(), identifiers.getCids())).thenReturn(expectedDefendants);

        final var result = defendantService.getDefendantsByCprIdentifiers("5673424");

        assertThat(result).isEqualTo(expectedDefendants);
        verify(defendantRepositoryFacade).findAllByDefendantIdInOrCIdIn(
            identifiers.getDefendantIds(), identifiers.getCids());
    }

    @Test
    void givenCprRecordHasNoIdentifiers_whenGetDefendantsByCprIdentifiers_thenReturnEmptyListWithoutQueryingRepository() {
        final var cprDefendant = CprDefendant.builder()
            .identifiers(CprIdentifier.builder().defendantIds(Collections.emptyList()).cids(Collections.emptyList()).build())
            .build();

        when(cprService.getCprDefendant("5673424")).thenReturn(Mono.just(cprDefendant));

        final var result = defendantService.getDefendantsByCprIdentifiers("5673424");

        assertThat(result).isEmpty();
        verify(defendantRepositoryFacade, org.mockito.Mockito.never()).findAllByDefendantIdInOrCIdIn(anyList(), anyList());
    }

    @Test
    void givenCprReturnsNoRecord_whenGetDefendantsByCprIdentifiers_thenThrowEntityNotFoundException() {
        when(cprService.getCprDefendant("5673424")).thenReturn(Mono.empty());

        assertThatThrownBy(() -> defendantService.getDefendantsByCprIdentifiers("5673424"))
            .isInstanceOf(EntityNotFoundException.class);
    }
}
