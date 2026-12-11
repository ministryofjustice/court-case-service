package uk.gov.justice.probation.courtcaseservice.service

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.verifyNoMoreInteractions
import org.mockito.kotlin.whenever
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.web.server.ResponseStatusException
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedAddress
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedAlias
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedDefendantDetails
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedGroupedOffenderMatches
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedMatchIdentifiers
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedName
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedOffenderDetails
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedOffenderMatch
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichedProbationDetails
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichmentResultRequest
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichmentSourceType
import uk.gov.justice.probation.courtcaseservice.controller.model.EnrichmentStatus
import uk.gov.justice.probation.courtcaseservice.jpa.entity.AddressPropertiesEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtCaseEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantType
import uk.gov.justice.probation.courtcaseservice.jpa.entity.GroupedOffenderMatchesEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDayEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingDefendantEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.HearingEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.NamePropertiesEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderMatchEntity
import uk.gov.justice.probation.courtcaseservice.jpa.entity.OffenderProbationStatus
import uk.gov.justice.probation.courtcaseservice.jpa.entity.Sex
import uk.gov.justice.probation.courtcaseservice.jpa.entity.SourceType
import uk.gov.justice.probation.courtcaseservice.jpa.repository.DefendantEnrichmentRepository
import uk.gov.justice.probation.courtcaseservice.jpa.repository.DefendantRepository
import uk.gov.justice.probation.courtcaseservice.jpa.repository.GroupedOffenderMatchRepository
import uk.gov.justice.probation.courtcaseservice.jpa.repository.OffenderRepository
import uk.gov.justice.probation.courtcaseservice.service.exceptions.EntityNotFoundException
import uk.gov.justice.probation.courtcaseservice.service.model.MatchType
import java.time.LocalDate
import java.util.Optional

@ExtendWith(MockitoExtension::class)
class EnrichmentResultServiceTest {
  @Mock
  lateinit var enrichmentRepository: DefendantEnrichmentRepository

  @Mock
  lateinit var defendantRepository: DefendantRepository

  @Mock
  lateinit var offenderRepository: OffenderRepository

  @Mock
  lateinit var groupedOffenderMatchRepository: GroupedOffenderMatchRepository

  @Mock
  lateinit var telemetryService: TelemetryService

  lateinit var service: EnrichmentResultService

  private val appender = ListAppender<ILoggingEvent>()
  private val logger = LoggerFactory.getLogger(EnrichmentResultService::class.java) as Logger

  @BeforeEach
  fun setUp() {
    service = EnrichmentResultService(
      enrichmentRepository,
      defendantRepository,
      OffenderEnrichmentService(offenderRepository),
      MatchEnrichmentService(groupedOffenderMatchRepository),
      EnrichmentTelemetryService(telemetryService),
    )
    appender.start()
    logger.addAppender(appender)
    TransactionSynchronizationManager.initSynchronization()
  }

  @AfterEach
  fun tearDown() {
    logger.detachAppender(appender)
    TransactionSynchronizationManager.clearSynchronization()
  }

  @Test
  fun `should log operational metadata and counts without personal data`() {
    givenDefendants(defendant())
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(
      Optional.of(OffenderEntity.builder().crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()),
    )
    service.persistEnrichmentResult(
      EnrichmentResultRequest(
        sourceType = EnrichmentSourceType.COMMON_PLATFORM,
        targetId = "2db153ed-a66f-4cad-8705-bc7520f4276d",
        status = EnrichmentStatus.NEEDS_REVIEW,
        defendant = EnrichedDefendantDetails(
          cprUUID = "person-record-id",
          name = EnrichedName(forename1 = "Alex", surname = "Example"),
          dateOfBirth = LocalDate.of(1990, 1, 2),
          address = EnrichedAddress(line1 = "Building", postcode = "AB1 2CD"),
        ),
        offender = EnrichedOffenderDetails(crn = "X12345", pnc = "example-pnc", cro = "example-cro"),
        groupedOffenderMatches = EnrichedGroupedOffenderMatches(
          listOf(
            EnrichedOffenderMatch(
              EnrichedMatchIdentifiers(crn = "X12345", aliases = listOf(EnrichedAlias(firstName = "Alias"))),
              rejected = true,
            ),
            EnrichedOffenderMatch(EnrichedMatchIdentifiers(crn = "X67890")),
          ),
        ),
        warnings = listOf("warning text"),
        enrichedBy = "court-case-enrichment-worker",
        jobRunId = "job-run-uuid",
      ),
    )

    assertThat(appender.list).isEmpty()
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    val message = appender.list.single().formattedMessage
    assertThat(message)
      .contains("sourceType=COMMON_PLATFORM", "targetId=2db153ed-a66f-4cad-8705-bc7520f4276d", "status=NEEDS_REVIEW", "jobRunId=job-run-uuid")
      .contains("hasDefendant=true", "hasOffender=true", "hasProbation=false")
      .contains("updatedDefendantCount=1", "submittedMatchCount=2", "submittedConfirmedMatchCount=0", "submittedRejectedMatchCount=1")
      .contains("submittedWarningCount=1", "submittedErrorCount=0")
      .doesNotContain("person-record-id", "Alex", "Example", "1990", "AB1 2CD", "X12345", "X67890", "example-pnc", "example-cro", "Alias", "warning text")
  }

  @Test
  fun `should not log success for a rolled back transaction`() {
    givenDefendants(defendant())

    service.persistEnrichmentResult(request())
    TransactionSynchronizationManager.getSynchronizations().forEach {
      it.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK)
    }

    assertThat(appender.list).isEmpty()
  }

  @Test
  fun `should merge defendant details preserving court data and omitted fields`() {
    val defendant = defendant()
    givenDefendants(defendant)

    service.persistEnrichmentResult(
      request().copy(
        defendant = EnrichedDefendantDetails(
          cprUUID = "cpr-id",
          name = EnrichedName(forename1 = "Updated"),
          address = EnrichedAddress(postcode = "NEW"),
          sex = "Female",
          dateOfBirth = LocalDate.of(1991, 2, 3),
        ),
      ),
    )

    verify(defendantRepository).save(defendant)
    assertThat(defendant.cprUUID).isEqualTo("cpr-id")
    assertThat(defendant.name.forename1).isEqualTo("Updated")
    assertThat(defendant.name.forename3).isEqualTo("Third")
    assertThat(defendant.defendantName).isEqualTo("Updated Third Original")
    assertThat(defendant.address.line1).isEqualTo("Original street")
    assertThat(defendant.address.postcode).isEqualTo("NEW")
    assertThat(defendant.sex).isEqualTo(Sex.FEMALE)
    assertThat(defendant.dateOfBirth).isEqualTo(LocalDate.of(1991, 2, 3))
    assertThat(defendant.personId).isEqualTo("person-id")
    assertThat(defendant.pnc).isEqualTo("court-pnc")
    assertThat(defendant.cro).isEqualTo("court-cro")
    assertThat(defendant.type).isEqualTo(DefendantType.PERSON)
    assertThat(defendant.isManualUpdate).isFalse()
    assertThat(defendant.isOffenderConfirmed).isFalse()
    verifyNoInteractions(offenderRepository, groupedOffenderMatchRepository)
  }

  @Test
  fun `should upsert and link an offender with probation details without treating it as a manual confirmation`() {
    val defendant = defendant()
    givenDefendants(defendant)
    whenever(offenderRepository.save(any<OffenderEntity>())).thenAnswer { it.arguments[0] }

    service.persistEnrichmentResult(
      request().copy(
        offender = EnrichedOffenderDetails("X12345", "offender-pnc", "offender-cro"),
        probation = EnrichedProbationDetails("CURRENT", false, true, LocalDate.of(2025, 1, 1), true),
      ),
    )

    val captor = argumentCaptor<OffenderEntity>()
    verify(offenderRepository).save(captor.capture())
    assertThat(defendant.offender).isSameAs(captor.firstValue)
    assertThat(defendant.crn).isEqualTo("X12345")
    assertThat(defendant.offender.pnc).isEqualTo("offender-pnc")
    assertThat(defendant.offender.cro).isEqualTo("offender-cro")
    assertThat(defendant.offender.probationStatus).isEqualTo(OffenderProbationStatus.CURRENT)
    assertThat(defendant.offender.awaitingPsr).isFalse()
    assertThat(defendant.offender.isBreach).isTrue()
    assertThat(defendant.offender.isPreSentenceActivity).isTrue()
    assertThat(defendant.offender.previouslyKnownTerminationDate).isEqualTo(LocalDate.of(2025, 1, 1))
    assertThat(defendant.pnc).isEqualTo("court-pnc")
    assertThat(defendant.isManualUpdate).isFalse()
    assertThat(defendant.isOffenderConfirmed).isFalse()
    verifyNoInteractions(telemetryService)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verify(telemetryService).trackEnrichmentDefendantLinkedEvent(defendant.defendantId, null, emptyList())
  }

  @Test
  fun `should include distinct court codes from active hearings in the committed event`() {
    val activeCase = CourtCaseEntity.builder().caseId("case-id").sourceType(SourceType.COMMON_PLATFORM).build()
    val deletedCase = CourtCaseEntity.builder().caseId("deleted-case").deleted(true).build()
    fun hearing(courtCase: CourtCaseEntity, deleted: Boolean = false, vararg days: HearingDayEntity) = HearingEntity.builder().courtCase(courtCase).deleted(deleted).hearingDays(days.toList()).build()
    fun day(code: String, deleted: Boolean = false) = HearingDayEntity.builder().courtCode(code).deleted(deleted).build()
    val defendant = defendant().withHearingDefendants(
      listOf(
        HearingDefendantEntity.builder().hearing(hearing(activeCase, false, day("B02"), day("B01"), day("B02"), day("DELETED_DAY", true))).build(),
        HearingDefendantEntity.builder().hearing(hearing(activeCase, false, day("B03"))).build(),
        HearingDefendantEntity.builder().hearing(hearing(activeCase, false, day("DELETED_DEFENDANT"))).deleted(true).build(),
        HearingDefendantEntity.builder().hearing(hearing(activeCase, true, day("DELETED_HEARING"))).build(),
        HearingDefendantEntity.builder().hearing(hearing(deletedCase, false, day("DELETED_CASE"))).build(),
      ),
    )
    givenDefendants(defendant)
    val offender = OffenderEntity.builder().crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(offender))

    service.persistEnrichmentResult(request().copy(offender = EnrichedOffenderDetails(crn = "X12345")))
    verifyNoInteractions(telemetryService)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verify(telemetryService).trackEnrichmentDefendantLinkedEvent(defendant.defendantId, null, listOf("B01", "B02", "B03"))
  }

  @Test
  fun `should emit events only for newly linked defendants after commit and not on retry`() {
    val first = defendant().withCId("cid")
    val second = defendant().withId(2L).withDefendantId("second-id").withCId("cid")
    val linked = defendant().withId(3L).withDefendantId("linked-id").withCId("cid")
      .withOffender(OffenderEntity.builder().crn("OLD").probationStatus(OffenderProbationStatus.CURRENT).build())
    val offender = OffenderEntity.builder().id(10L).crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()
    whenever(enrichmentRepository.findLibraDefendantsForEnrichment("cid")).thenReturn(listOf(first, second, linked))
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(offender))
    val result = request().copy(
      sourceType = EnrichmentSourceType.LIBRA,
      targetId = "cid",
      offender = EnrichedOffenderDetails(crn = "X12345"),
    )

    service.persistEnrichmentResult(result)
    verifyNoInteractions(telemetryService)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verify(telemetryService).trackEnrichmentDefendantLinkedEvent(first.defendantId, "cid", emptyList())
    verify(telemetryService).trackEnrichmentDefendantLinkedEvent(second.defendantId, "cid", emptyList())
    verifyNoMoreInteractions(telemetryService)

    TransactionSynchronizationManager.clearSynchronization()
    TransactionSynchronizationManager.initSynchronization()
    service.persistEnrichmentResult(result)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoMoreInteractions(telemetryService)
  }

  @Test
  fun `should not emit a linked event when the transaction rolls back`() {
    val defendant = defendant()
    givenDefendants(defendant)
    val offender = OffenderEntity.builder().crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(offender))

    service.persistEnrichmentResult(request().copy(offender = EnrichedOffenderDetails(crn = "X12345")))
    TransactionSynchronizationManager.getSynchronizations().forEach {
      it.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK)
    }
    verifyNoInteractions(telemetryService)
  }

  @Test
  fun `should merge existing offender data and apply explicit false values`() {
    val offender = OffenderEntity.builder().crn("X12345").pnc("existing-pnc").cro("existing-cro")
      .probationStatus(OffenderProbationStatus.CURRENT).breach(true).preSentenceActivity(true)
      .awaitingPsr(true).suspendedSentenceOrder(true).build()
    val defendant = defendant().withOffender(offender)
    givenDefendants(defendant)
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(offender))

    service.persistEnrichmentResult(request().copy(probation = EnrichedProbationDetails(breach = false, preSentenceActivity = false)))

    assertThat(defendant.offender.isBreach).isFalse()
    assertThat(defendant.offender.isPreSentenceActivity).isFalse()
    assertThat(defendant.offender.awaitingPsr).isTrue()
    assertThat(defendant.offender.isSuspendedSentenceOrder).isTrue()
    assertThat(defendant.offender.pnc).isEqualTo("existing-pnc")
    assertThat(defendant.offender.probationStatus).isEqualTo(OffenderProbationStatus.CURRENT)
  }

  @Test
  fun `should reject identifier only enrichment for a new CRN without changing the existing link`() {
    val existing = OffenderEntity.builder().crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()
    val defendant = defendant().withOffender(existing)
    givenDefendants(defendant)

    assertThatThrownBy {
      service.persistEnrichmentResult(request().copy(offender = EnrichedOffenderDetails(crn = "X999999")))
    }
      .isInstanceOf(ResponseStatusException::class.java)
      .satisfies({
        assertThat((it as ResponseStatusException).statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(it.reason).contains("probation status is required")
      })

    assertThat(defendant.offender).isSameAs(existing)
    verifyNoInteractions(defendantRepository, groupedOffenderMatchRepository)
    assertThat(appender.list.single().level).isEqualTo(Level.WARN)
    assertThat(appender.list.single().formattedMessage)
      .contains("reason=MISSING_PROBATION_STATUS", "sourceType=COMMON_PLATFORM", "targetId=2db153ed-a66f-4cad-8705-bc7520f4276d")
      .doesNotContain("X12345", "X999999")
  }

  @Test
  fun `should reject a new CRN when probation details omit the status`() {
    val defendant = defendant()
    givenDefendants(defendant)

    assertThatThrownBy {
      service.persistEnrichmentResult(
        request().copy(
          offender = EnrichedOffenderDetails(crn = "X999999"),
          probation = EnrichedProbationDetails(breach = true),
        ),
      )
    }
      .isInstanceOf(ResponseStatusException::class.java)
      .satisfies({ assertThat((it as ResponseStatusException).statusCode).isEqualTo(HttpStatus.BAD_REQUEST) })

    assertThat(defendant.offender).isNull()
    verifyNoInteractions(defendantRepository, groupedOffenderMatchRepository)
    verifyNoInteractions(telemetryService)
  }

  @Test
  fun `should reject identifier only enrichment for an existing offender without a status`() {
    givenDefendants(defendant())
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(OffenderEntity.builder().crn("X12345").build()))

    assertThatThrownBy {
      service.persistEnrichmentResult(request().copy(offender = EnrichedOffenderDetails(crn = "X12345")))
    }
      .isInstanceOf(ResponseStatusException::class.java)
      .satisfies({ assertThat((it as ResponseStatusException).statusCode).isEqualTo(HttpStatus.BAD_REQUEST) })

    verifyNoInteractions(defendantRepository, groupedOffenderMatchRepository)
  }

  @Test
  fun `should link an existing offender using its stored probation status for identifier only enrichment`() {
    val defendant = defendant()
    val existing = OffenderEntity.builder().crn("X12345").probationStatus(OffenderProbationStatus.PREVIOUSLY_KNOWN).build()
    givenDefendants(defendant)
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(existing))

    service.persistEnrichmentResult(request().copy(offender = EnrichedOffenderDetails(crn = "X12345", pnc = "new-pnc")))

    verify(defendantRepository).save(defendant)
    assertThat(defendant.offender.pnc).isEqualTo("new-pnc")
    assertThat(defendant.offender.probationStatus).isEqualTo(OffenderProbationStatus.PREVIOUSLY_KNOWN)
    assertThat(defendant.offender.probationStatusDetail.status).isEqualTo("PREVIOUSLY_KNOWN")
  }

  @Test
  fun `should preserve an existing link when no match is returned`() {
    val offender = OffenderEntity.builder().crn("X12345").build()
    val defendant = defendant().withOffender(offender)
    givenDefendants(defendant)

    service.persistEnrichmentResult(request().copy(status = EnrichmentStatus.NO_MATCH))

    assertThat(defendant.offender).isSameAs(offender)
    verifyNoInteractions(offenderRepository, groupedOffenderMatchRepository)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoInteractions(telemetryService)
  }

  @Test
  fun `should not emit a linked event when no offender is returned`() {
    givenDefendants(defendant())

    service.persistEnrichmentResult(request().copy(status = EnrichmentStatus.NO_MATCH))
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoInteractions(telemetryService)
  }

  @Test
  fun `should update every defendant sharing a libra CID`() {
    val first = defendant()
    val second = defendant().withId(2L).withDefendantId("second-id")
    whenever(enrichmentRepository.findLibraDefendantsForEnrichment("cid")).thenReturn(listOf(first, second))

    service.persistEnrichmentResult(
      request().copy(sourceType = EnrichmentSourceType.LIBRA, targetId = "cid", defendant = EnrichedDefendantDetails(cprUUID = "cpr-id")),
    )

    verify(defendantRepository).save(first)
    verify(defendantRepository).save(second)
    assertThat(first.cprUUID).isEqualTo("cpr-id")
    assertThat(second.cprUUID).isEqualTo("cpr-id")
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    assertThat(appender.list.single().formattedMessage).contains("updatedDefendantCount=2")
  }

  @Test
  fun `should update the same offender for defendants sharing a CID`() {
    val first = defendant()
    val second = defendant().withId(2L).withDefendantId("second-id")
    val existing = OffenderEntity.builder().id(10L).crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()
    whenever(enrichmentRepository.findLibraDefendantsForEnrichment("cid")).thenReturn(listOf(first, second))
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(existing))

    service.persistEnrichmentResult(
      request().copy(
        sourceType = EnrichmentSourceType.LIBRA,
        targetId = "cid",
        offender = EnrichedOffenderDetails(crn = "X12345", pnc = "new-pnc"),
      ),
    )

    verify(offenderRepository, times(2)).findByCrn("X12345")
    verifyNoMoreInteractions(offenderRepository)
    assertThat(first.offender).isSameAs(existing)
    assertThat(second.offender).isSameAs(existing)
    assertThat(existing.pnc).isEqualTo("new-pnc")
  }

  @Test
  fun `should retain separate offender links when defendants use different existing CRNs`() {
    val firstOffender = OffenderEntity.builder().id(10L).crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()
    val secondOffender = OffenderEntity.builder().id(11L).crn("X67890").probationStatus(OffenderProbationStatus.CURRENT).build()
    val first = defendant().withOffender(firstOffender)
    val second = defendant().withId(2L).withDefendantId("second-id").withOffender(secondOffender)
    whenever(enrichmentRepository.findLibraDefendantsForEnrichment("cid")).thenReturn(listOf(first, second))
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(firstOffender))
    whenever(offenderRepository.findByCrn("X67890")).thenReturn(Optional.of(secondOffender))

    service.persistEnrichmentResult(
      request().copy(sourceType = EnrichmentSourceType.LIBRA, targetId = "cid", probation = EnrichedProbationDetails(breach = true)),
    )

    verify(offenderRepository).findByCrn("X12345")
    verify(offenderRepository).findByCrn("X67890")
    assertThat(first.offender).isSameAs(firstOffender)
    assertThat(second.offender).isSameAs(secondOffender)
    assertThat(firstOffender.isBreach).isTrue()
    assertThat(secondOffender.isBreach).isTrue()
  }

  @Test
  fun `should reject all updates if any target has been manually updated`() {
    givenDefendants(defendant().withManualUpdate(true))

    assertThatThrownBy { service.persistEnrichmentResult(request()) }
      .isInstanceOf(ResponseStatusException::class.java)
      .satisfies({ assertThat((it as ResponseStatusException).statusCode).isEqualTo(HttpStatus.CONFLICT) })

    verifyNoInteractions(defendantRepository, offenderRepository, groupedOffenderMatchRepository)
    assertThat(appender.list.single().level).isEqualTo(Level.INFO)
    assertThat(appender.list.single().formattedMessage)
      .contains("reason=MANUALLY_UPDATED", "sourceType=COMMON_PLATFORM", "targetId=2db153ed-a66f-4cad-8705-bc7520f4276d", "jobRunId=null")
  }

  @Test
  fun `should return not found for an unknown target`() {
    assertThatThrownBy { service.persistEnrichmentResult(request()) }
      .isInstanceOf(EntityNotFoundException::class.java)

    verifyNoInteractions(defendantRepository, offenderRepository, groupedOffenderMatchRepository)
    assertThat(appender.list.single().level).isEqualTo(Level.WARN)
    assertThat(appender.list.single().formattedMessage).contains("reason=TARGET_NOT_FOUND", "targetId=2db153ed-a66f-4cad-8705-bc7520f4276d")
  }

  @Test
  fun `should reject probation details without an existing or supplied CRN`() {
    givenDefendants(defendant())

    assertThatThrownBy { service.persistEnrichmentResult(request().copy(probation = EnrichedProbationDetails(breach = true))) }
      .isInstanceOf(ResponseStatusException::class.java)
      .satisfies({ assertThat((it as ResponseStatusException).statusCode).isEqualTo(HttpStatus.BAD_REQUEST) })
    verifyNoInteractions(defendantRepository, offenderRepository)
    assertThat(appender.list.single().level).isEqualTo(Level.WARN)
    assertThat(appender.list.single().formattedMessage).contains("reason=MISSING_CRN", "targetId=2db153ed-a66f-4cad-8705-bc7520f4276d")
  }

  @Test
  fun `should persist grouped matches once per active case with aliases and identifiers`() {
    val defendant = defendantWithHearings()
    givenDefendants(defendant)

    service.persistEnrichmentResult(
      request().copy(
        groupedOffenderMatches = EnrichedGroupedOffenderMatches(
          listOf(
            EnrichedOffenderMatch(
              EnrichedMatchIdentifiers("X12345", "pnc", "cro", listOf(EnrichedAlias("Alias", "Surname", listOf("Middle")))),
              confirmed = true,
            ),
          ),
        ),
      ),
    )

    val captor = argumentCaptor<GroupedOffenderMatchesEntity>()
    verify(groupedOffenderMatchRepository).save(captor.capture())
    val group = captor.firstValue
    assertThat(group.caseId).isEqualTo("case-id")
    assertThat(group.defendantId).isEqualTo("2db153ed-a66f-4cad-8705-bc7520f4276d")
    val match = group.offenderMatches.single()
    assertThat(match.group).isSameAs(group)
    assertThat(match.crn).isEqualTo("X12345")
    assertThat(match.pnc).isEqualTo("pnc")
    assertThat(match.cro).isEqualTo("cro")
    assertThat(match.matchType).isEqualTo(MatchType.NAME_DOB_ALIAS)
    assertThat(match.confirmed).isTrue()
    assertThat(match.rejected).isFalse()
    assertThat(match.aliases.single().middleNames).containsExactly("Middle")
  }

  @Test
  fun `should preserve match decisions on retries and clear matches only for an explicit empty list`() {
    val defendant = defendantWithHearings()
    givenDefendants(defendant)
    val group = GroupedOffenderMatchesEntity.builder().caseId("case-id").defendantId("2db153ed-a66f-4cad-8705-bc7520f4276d")
      .offenderMatches(
        mutableListOf(
          OffenderMatchEntity.builder().crn("X12345").confirmed(true).rejected(false).build(),
        ),
      ).build()
    whenever(groupedOffenderMatchRepository.findByCaseIdAndDefendantId("case-id", "2db153ed-a66f-4cad-8705-bc7520f4276d")).thenReturn(Optional.of(group))
    val request = request().copy(
      groupedOffenderMatches = EnrichedGroupedOffenderMatches(listOf(EnrichedOffenderMatch(EnrichedMatchIdentifiers("X12345", pnc = "new-pnc")))),
    )

    service.persistEnrichmentResult(request)
    assertThat(group.offenderMatches.single().confirmed).isTrue()
    assertThat(group.offenderMatches.single().pnc).isEqualTo("new-pnc")

    service.persistEnrichmentResult(request.copy(groupedOffenderMatches = EnrichedGroupedOffenderMatches(emptyList())))
    assertThat(group.offenderMatches).isEmpty()
  }

  @Test
  fun `should emit possible match event for first matches after commit`() {
    val courtCase = CourtCaseEntity.builder().caseId("case-id").sourceType(SourceType.COMMON_PLATFORM).build()
    val hearing = HearingEntity.builder().courtCase(courtCase)
      .hearingDays(listOf(HearingDayEntity.builder().courtCode("B01").build())).build()
    val secondCase = CourtCaseEntity.builder().caseId("second-case").sourceType(SourceType.COMMON_PLATFORM).build()
    val secondHearing = HearingEntity.builder().courtCase(secondCase)
      .hearingDays(listOf(HearingDayEntity.builder().courtCode("B02").build())).build()
    val defendant = defendant().withCId("cid").withHearingDefendants(
      listOf(HearingDefendantEntity.builder().hearing(hearing).build(), HearingDefendantEntity.builder().hearing(secondHearing).build()),
    )
    givenDefendants(defendant)

    service.persistEnrichmentResult(request().copy(groupedOffenderMatches = possibleMatches("X12345")))
    val groups = argumentCaptor<GroupedOffenderMatchesEntity>()
    verify(groupedOffenderMatchRepository, times(2)).save(groups.capture())
    assertThat(groups.allValues.map { it.caseId }).containsExactlyInAnyOrder("case-id", "second-case")
    verifyNoInteractions(telemetryService)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verify(telemetryService).trackEnrichmentPossibleMatchesAddedEvent(defendant.defendantId, "cid", listOf("B01", "B02"))
    verifyNoMoreInteractions(telemetryService)
  }

  @Test
  fun `should emit possible match event only when new undecided match is added to existing group`() {
    val defendant = defendantWithHearings()
    givenDefendants(defendant)
    val group = GroupedOffenderMatchesEntity.builder().caseId("case-id").defendantId(defendant.defendantId)
      .offenderMatches(mutableListOf(OffenderMatchEntity.builder().crn("X12345").confirmed(false).rejected(false).build()))
      .build()
    whenever(groupedOffenderMatchRepository.findByCaseIdAndDefendantId("case-id", defendant.defendantId)).thenReturn(Optional.of(group))
    val result = request().copy(groupedOffenderMatches = possibleMatches("x12345", "X67890"))

    service.persistEnrichmentResult(result)
    assertThat(group.offenderMatches).extracting<String> { it.crn }.containsExactlyInAnyOrder("X12345", "X67890")
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verify(telemetryService).trackEnrichmentPossibleMatchesAddedEvent(defendant.defendantId, null, emptyList())

    TransactionSynchronizationManager.clearSynchronization()
    TransactionSynchronizationManager.initSynchronization()
    service.persistEnrichmentResult(result)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoMoreInteractions(telemetryService)
  }

  @Test
  fun `should not emit possible match event for decided matches or preserved decisions`() {
    val defendant = defendantWithHearings()
    givenDefendants(defendant)
    val group = GroupedOffenderMatchesEntity.builder().caseId("case-id").defendantId(defendant.defendantId)
      .offenderMatches(mutableListOf(OffenderMatchEntity.builder().crn("X12345").confirmed(false).rejected(true).build()))
      .build()
    whenever(groupedOffenderMatchRepository.findByCaseIdAndDefendantId("case-id", defendant.defendantId)).thenReturn(Optional.of(group))
    val matches = EnrichedGroupedOffenderMatches(
      listOf(
        EnrichedOffenderMatch(EnrichedMatchIdentifiers("X12345")),
        EnrichedOffenderMatch(EnrichedMatchIdentifiers("X67890"), rejected = true),
        EnrichedOffenderMatch(EnrichedMatchIdentifiers("X11111"), confirmed = true),
      ),
    )

    service.persistEnrichmentResult(request().copy(groupedOffenderMatches = matches))
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoInteractions(telemetryService)
  }

  @Test
  fun `should not emit possible match event when linked or confirmed no record`() {
    val defendant = defendantWithHearings().withOffender(OffenderEntity.builder().crn("OLD").build())
    givenDefendants(defendant)
    val result = request().copy(groupedOffenderMatches = possibleMatches("X12345"))
    service.persistEnrichmentResult(result)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoInteractions(telemetryService)

    TransactionSynchronizationManager.clearSynchronization()
    TransactionSynchronizationManager.initSynchronization()
    givenDefendants(defendantWithHearings().withOffenderConfirmed(true))
    service.persistEnrichmentResult(result)
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoInteractions(telemetryService)
  }

  @Test
  fun `should not emit possible match event if automatically linked or rolled back`() {
    val defendant = defendantWithHearings()
    givenDefendants(defendant)
    val offender = OffenderEntity.builder().crn("X12345").probationStatus(OffenderProbationStatus.CURRENT).build()
    whenever(offenderRepository.findByCrn("X12345")).thenReturn(Optional.of(offender))
    val matches = possibleMatches("X67890")
    service.persistEnrichmentResult(request().copy(offender = EnrichedOffenderDetails(crn = "X12345"), groupedOffenderMatches = matches))
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verify(telemetryService).trackEnrichmentDefendantLinkedEvent(defendant.defendantId, null, emptyList())
    verifyNoMoreInteractions(telemetryService)

    TransactionSynchronizationManager.clearSynchronization()
    TransactionSynchronizationManager.initSynchronization()
    givenDefendants(defendantWithHearings())
    service.persistEnrichmentResult(request().copy(groupedOffenderMatches = matches))
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK) }
    verifyNoMoreInteractions(telemetryService)
  }

  @Test
  fun `should not emit possible match event without an active case`() {
    givenDefendants(defendant())
    service.persistEnrichmentResult(request().copy(groupedOffenderMatches = possibleMatches("X12345")))
    TransactionSynchronizationManager.getSynchronizations().forEach { it.afterCommit() }
    verifyNoInteractions(telemetryService)
  }

  private fun possibleMatches(vararg crns: String) = EnrichedGroupedOffenderMatches(
    crns.map { EnrichedOffenderMatch(EnrichedMatchIdentifiers(it)) },
  )

  private fun request() = EnrichmentResultRequest(
    sourceType = EnrichmentSourceType.COMMON_PLATFORM,
    targetId = "2db153ed-a66f-4cad-8705-bc7520f4276d",
    status = EnrichmentStatus.ENRICHED,
    enrichedBy = "worker",
  )

  private fun givenDefendants(defendant: DefendantEntity) {
    whenever(enrichmentRepository.findCommonPlatformDefendantForEnrichment("2db153ed-a66f-4cad-8705-bc7520f4276d"))
      .thenReturn(defendant)
  }

  private fun defendant(): DefendantEntity = DefendantEntity.builder()
    .id(1L).defendantId("2db153ed-a66f-4cad-8705-bc7520f4276d").personId("person-id")
    .name(NamePropertiesEntity.builder().forename1("Original").forename3("Third").surname("Original").build())
    .defendantName("Original Third Original")
    .address(AddressPropertiesEntity.builder().line1("Original street").postcode("OLD").build())
    .sex(Sex.MALE).type(DefendantType.PERSON).pnc("court-pnc").cro("court-cro")
    .hearingDefendants(emptyList()).build()

  private fun defendantWithHearings(): DefendantEntity {
    val courtCase = CourtCaseEntity.builder().caseId("case-id").sourceType(SourceType.COMMON_PLATFORM).build()
    val hearing = HearingEntity.builder().courtCase(courtCase).build()
    return defendant().withHearingDefendants(
      listOf(
        HearingDefendantEntity.builder().hearing(hearing).build(),
        HearingDefendantEntity.builder().hearing(hearing).build(),
        HearingDefendantEntity.builder().hearing(hearing).deleted(true).build(),
      ),
    )
  }
}
