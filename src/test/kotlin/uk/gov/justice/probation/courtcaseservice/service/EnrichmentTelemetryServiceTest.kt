package uk.gov.justice.probation.courtcaseservice.service

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.springframework.transaction.support.TransactionSynchronizationManager
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtCaseEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDayEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDefendantEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity

@ExtendWith(MockitoExtension::class)
class EnrichmentTelemetryServiceTest {
  @Mock
  lateinit var telemetryService: TelemetryService

  @BeforeEach
  fun setUp() {
    TransactionSynchronizationManager.initSynchronization()
  }

  @AfterEach
  fun tearDown() {
    TransactionSynchronizationManager.clearSynchronization()
  }

  @Test
  fun `should capture event dimensions before commit`() {
    val days = mutableListOf(HearingDayEntity.builder().courtCode("B01").build())
    val hearing = HearingEntity.builder().courtCase(CourtCaseEntity.builder().build()).hearingDays(days).build()
    val defendant = DefendantEntity.builder().defendantId("defendant").cId("cid")
      .hearingDefendants(listOf(HearingDefendantEntity.builder().hearing(hearing).build())).build()

    EnrichmentTelemetryService(telemetryService).publishAfterCommit(defendant, true, true)
    defendant.update(defendant.withCId("changed"))
    days.clear()

    verifyNoInteractions(telemetryService)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verify(telemetryService).trackEnrichmentPossibleMatchesAddedEvent("defendant", "cid", listOf("B01"))
  }
}
