package uk.gov.justice.probation.courtcaseservice.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.DefendantRaw;
import uk.gov.justice.probation.courtcaseservice.controller.model.raw.RawEntityMapper;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.repository.DefendantRepositoryFacade;
import uk.gov.justice.probation.courtcaseservice.restclient.cprseervice.CprDefendant;
import uk.gov.justice.probation.courtcaseservice.restclient.cprseervice.CprIdentifier;
import uk.gov.justice.probation.courtcaseservice.service.exceptions.EntityNotFoundException;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@AllArgsConstructor(onConstructor_ = @Autowired)
public class DefendantService {

    private final CprService cprService;
    private final DefendantRepositoryFacade defendantRepositoryFacade;

    public List<DefendantEntity> getDefendantsByCprIdentifiers(String id) {
        final CprDefendant cprDefendant = cprService.getCprDefendant(id)
            .blockOptional()
            .orElseThrow(() -> new EntityNotFoundException("No CPR canonical record found for id '%s'", id));

        final CprIdentifier identifiers = cprDefendant.getIdentifiers();
        final List<String> defendantIds = Optional.ofNullable(identifiers)
            .map(CprIdentifier::getDefendantIds)
            .orElse(Collections.emptyList());
        final List<String> cIds = Optional.ofNullable(identifiers)
            .map(CprIdentifier::getCids)
            .orElse(Collections.emptyList());

        if (defendantIds.isEmpty() && cIds.isEmpty()) {
            log.info("No defendantIds or cids were returned by CPR for id '{}'", id);
            return Collections.emptyList();
        }

        return defendantRepositoryFacade.findAllByDefendantIdInOrCIdIn(defendantIds, cIds);
    }

    /**
     * Same lookup as {@link #getDefendantsByCprIdentifiers(String)}, but each {@link DefendantEntity} is mapped
     * onto {@link DefendantRaw} instead: a 1:1 mirror of the {@code DEFENDANT}/{@code OFFENDER} tables, including
     * primary keys and audit columns, with every column present even when {@code null}.
     */
    public List<DefendantRaw> getDefendantRawRecordsByCprIdentifiers(String id) {
        return getDefendantsByCprIdentifiers(id).stream()
            .map(RawEntityMapper::toDefendantRaw)
            .toList();
    }
}
