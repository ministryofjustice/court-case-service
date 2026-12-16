package uk.gov.justice.probation.courtcaseservice.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichmentResultRequest
import uk.gov.justice.probation.courtcaseservice.controller.model.GroupedOffenderMatchesRequest
import uk.gov.justice.probation.courtcaseservice.controller.model.MatchIdentifiers
import uk.gov.justice.probation.courtcaseservice.controller.model.OffenderMatchAlias
import uk.gov.justice.probation.courtcaseservice.controller.model.OffenderMatchRequest
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.SourceType
import uk.gov.justice.probation.courtcaseservice.jpa.repository.GroupedOffenderMatchRepository
import uk.gov.justice.probation.courtcaseservice.service.mapper.OffenderMatchMapper
import uk.gov.justice.probation.courtcaseservice.service.model.MatchType

@Service
class MatchEnrichmentService(
  private val groupedOffenderMatchRepository: GroupedOffenderMatchRepository,
) {
  fun updateGroupedMatches(defendantEntity: DefendantEntity, enrichmentResultRequest: EnrichmentResultRequest, sourceType: SourceType): Boolean {
    val submittedMatches = enrichmentResultRequest.groupedOffenderMatches?.matches ?: return false
    val matches = submittedMatches.distinctBy { it.matchIdentifiers.crn.trim().uppercase() }
    if (matches.size < submittedMatches.size) {
      log.warn(
        "Discarded duplicate enrichment matches: sourceType={} targetId={} jobRunId={} submittedMatchCount={} distinctCrnCount={}",
        enrichmentResultRequest.sourceType,
        enrichmentResultRequest.targetId,
        enrichmentResultRequest.jobRunId,
        submittedMatches.size,
        matches.size,
      )
    }
    val matchRequest = GroupedOffenderMatchesRequest(
      matches.map { match ->
        val identifiers = match.matchIdentifiers
        OffenderMatchRequest(
          MatchIdentifiers(
            identifiers.crn,
            identifiers.pnc,
            identifiers.cro,
            identifiers.aliases?.map { OffenderMatchAlias(null, it.firstName, it.middleNames, it.surname, null) },
          ),
          MatchType.valueOf(match.matchType.name),
          match.confirmed,
          match.rejected,
          null,
        )
      },
    )
    return defendantEntity.hearingDefendants
      .filter { !it.isDeleted && !it.hearing.isDeleted && !it.hearing.courtCase.isDeleted && it.hearing.sourceType == sourceType }
      .map { it.hearing.caseId }
      .distinct()
      .map { caseId -> updateCaseMatches(caseId, defendantEntity.defendantId, matchRequest) }
      .any { it }
  }

  private fun updateCaseMatches(caseId: String, defendantId: String, matchRequest: GroupedOffenderMatchesRequest): Boolean {
    val existingGroup = groupedOffenderMatchRepository.findByCaseIdAndDefendantId(caseId, defendantId)
    val existingMatches = existingGroup.map { it.offenderMatches }.orElse(emptyList())
    val hasNewSelectableMatch = matchRequest.matches.any { match ->
      !match.confirmed &&
        !match.rejected &&
        existingMatches.none { it.crn.equals(match.matchIdentifiers.crn, ignoreCase = true) }
    }
    val group = existingGroup
      .map { OffenderMatchMapper.update(caseId, defendantId, it, matchRequest) }
      .orElseGet { OffenderMatchMapper.newGroupedMatchesOf(defendantId, matchRequest, caseId) }
    groupedOffenderMatchRepository.save(group)
    return hasNewSelectableMatch
  }

  private companion object {
    private val log = LoggerFactory.getLogger(EnrichmentResultService::class.java)
  }
}
