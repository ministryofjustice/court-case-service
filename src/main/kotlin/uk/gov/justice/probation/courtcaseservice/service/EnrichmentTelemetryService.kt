package uk.gov.justice.probation.courtcaseservice.service

import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity

@Service
class EnrichmentTelemetryService(
  private val telemetryService: TelemetryService,
) {
  fun publishAfterCommit(defendant: DefendantEntity, wasUnlinked: Boolean, hasNewSelectableMatch: Boolean) {
    val event = when {
      wasUnlinked && defendant.offender != null -> Event.LINKED
      defendant.offender == null && !defendant.isOffenderConfirmed && hasNewSelectableMatch -> Event.POSSIBLE_MATCHES_ADDED
      else -> return
    }
    val defendantId = defendant.defendantId
    val cId = defendant.cId
    val courtCodes = activeCourtCodes(defendant)

    TransactionSynchronizationManager.registerSynchronization(object : TransactionSynchronization {
      override fun afterCommit() {
        when (event) {
          Event.LINKED -> telemetryService.trackEnrichmentDefendantLinkedEvent(defendantId, cId, courtCodes)
          Event.POSSIBLE_MATCHES_ADDED -> telemetryService.trackEnrichmentPossibleMatchesAddedEvent(defendantId, cId, courtCodes)
        }
      }
    })
  }

  private fun activeCourtCodes(defendant: DefendantEntity): List<String> = defendant.hearingDefendants.orEmpty()
    .filter { !it.isDeleted && !it.hearing.isDeleted && !it.hearing.courtCase.isDeleted }
    .flatMap { it.hearing.hearingDays.orEmpty() }
    .filter { !it.isDeleted }
    .mapNotNull { it.courtCode }
    .filter { it.isNotBlank() }
    .distinct()
    .sorted()

  private enum class Event {
    LINKED,
    POSSIBLE_MATCHES_ADDED,
  }
}
