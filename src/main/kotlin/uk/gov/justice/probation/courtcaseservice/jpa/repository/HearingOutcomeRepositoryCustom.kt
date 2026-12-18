package uk.gov.justice.probation.courtcaseservice.jpa.repository

import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingOutcomeItemState
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingOutcomeSearchRequest
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingOutcomeSortFields.DEFENDANT_NAME
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingOutcomeSortFields.HEARING_DATE
import uk.gov.justice.probation.courtcaseservice.controller.model.HearingOutcomeSortFields.PROBATION_STATUS
import uk.gov.justice.probation.courtcaseservice.controller.model.SortOrder
import uk.gov.justice.probation.courtcaseservice.jpa.dto.HearingDefendantDTO
import java.time.LocalDate

@Repository
class HearingOutcomeRepositoryCustom(
  private val entityManager: EntityManager,
  @Value("\${hearing-outcomes.resultedCasesDaysOffset:14}") private val resultedCasesDaysOffset: Long = 14,
) {

  @Transactional
  fun findByCourtCodeAndHearingOutcome(
    courtCode: String,
    hearingOutcomeSearchRequest: HearingOutcomeSearchRequest,
  ): PageImpl<Pair<HearingDefendantDTO, LocalDate>> {
    val pageable: Pageable = Pageable.ofSize(hearingOutcomeSearchRequest.size).withPage(if (hearingOutcomeSearchRequest.page > 0) hearingOutcomeSearchRequest.page - 1 else 0)

    val filterBuilder = StringBuilder()

    val queryParams = LinkedHashMap<String, Any>()
    queryParams["courtCode"] = courtCode

    hearingOutcomeSearchRequest.state?.let {
      filterBuilder.append(" and ho.state = :state ")
      queryParams["state"] = it.name

      // a special case for resulted cases state to return only cases resulted within the last resultedCasesDaysOffset (default 14) days
      if (it == HearingOutcomeItemState.RESULTED) {
        filterBuilder.append(" and ho.resulted_date > :resultedDate ")
        queryParams["resultedDate"] = LocalDate.now().minusDays(resultedCasesDaysOffset).atTime(0, 0, 0)
      }
    }

    hearingOutcomeSearchRequest.assignedToUuid?.let {
      if (it.isNotEmpty()) {
        filterBuilder.append(" and assigned_to_uuid in (:assignedToUuid) ")
        queryParams["assignedToUuid"] = hearingOutcomeSearchRequest.assignedToUuid
      }
    }

    hearingOutcomeSearchRequest.outcomeType?.let { outcomeTypes ->
      if (outcomeTypes.isNotEmpty()) {
        filterBuilder.append("and outcome_type in (:outcomeTypes)")
        queryParams["outcomeTypes"] = hearingOutcomeSearchRequest.outcomeType.map { it.name }
      }
    }

    // include sort by id to ensure consistency throughout pagination
    val orderByBuilder = StringBuilder(" order by ")
    if (hearingOutcomeSearchRequest.sortBy == null) {
      orderByBuilder.append("hday2.hearing_day, hd.id")
    } else {
      val direction = hearingOutcomeSearchRequest.order?.name ?: SortOrder.ASC.name
      when (hearingOutcomeSearchRequest.sortBy) {
        HEARING_DATE -> orderByBuilder.append("hday2.hearing_day $direction, hd.id $direction")

        DEFENDANT_NAME -> orderByBuilder.append("lower(coalesce(text(json(d.\"name\")->'surname'), d.defendant_name)) $direction, hd.id $direction")

        PROBATION_STATUS -> orderByBuilder.append(
          """CASE
            WHEN o.probation_status = 'CURRENT' THEN 1
            WHEN o.probation_status = 'PREVIOUSLY_KNOWN' THEN 2
            WHEN o.probation_status = 'NOT_SENTENCED' THEN 3
            ELSE 4
          END $direction, hd.id $direction""",
        )
      }
    }

    val courtRoomParamName = "courtRoom"

    val hasCourtRoomFilter = hearingOutcomeSearchRequest.courtRoom.isNotEmpty()
    if (hasCourtRoomFilter) {
      queryParams[courtRoomParamName] = hearingOutcomeSearchRequest.courtRoom
    }

    val coreQuery = """
            from hearing_defendant hd
            left join defendant d on d.id = hd.fk_defendant_id
            left join offender o on o.id = d.fk_offender_id
            inner join hearing_outcome ho on ho.fk_hearing_defendant_id = hd.id
            $filterBuilder
            inner join
                (
                    select fk_hearing_id as hday_hearing_id, min(hearing_day) as hearing_day from hearing_day
                        where hearing_day.court_code = :courtCode
                        ${ if (hasCourtRoomFilter) " and hearing_day.court_room in (:$courtRoomParamName) " else "" }
                        group by fk_hearing_id
                ) hday2
            on hday2.hday_hearing_id = hd.fk_hearing_id	
            where ho.deleted = false and hd.deleted = false
            
            """

    val searchQuery = """
            select
            hd.*, hday2.hearing_day as hearing_day
            $coreQuery  
            $orderByBuilder
        """

    val countQuery = """
            select
            count(hd.id)
            $coreQuery  
        """

    val jpaQuery = entityManager.createNativeQuery(searchQuery, "search_hearing_outcomes_custom")
    val countJpaQuery = entityManager.createNativeQuery(countQuery)

    queryParams.entries.forEach {
      jpaQuery.setParameter(it.key, it.value)
      countJpaQuery.setParameter(it.key, it.value)
    }

    jpaQuery.firstResult = pageable.pageNumber * pageable.pageSize
    jpaQuery.maxResults = pageable.pageSize

    val content = jpaQuery.resultList.map { (it as Array<Any>) }.map { Pair(getHearingDefendantDTO(it[0] as HearingDefendantDTO), it[1] as LocalDate) }
    val count = (countJpaQuery.singleResult as Long)

    return PageImpl(content, pageable, count)
  }

  fun getHearingDefendantDTO(hearingDefendantDto: HearingDefendantDTO): HearingDefendantDTO {
    var hearingDefendant: HearingDefendantDTO = hearingDefendantDto

    val offencesHearingDefendant = entityManager.createQuery(
      "select hd from HearingDefendantDTO hd JOIN FETCH hd.offences ho where hd.id = :hearingDefendantId",
      HearingDefendantDTO::class.java,
    ).setParameter("hearingDefendantId", hearingDefendantDto.id).resultList

    val defendantHearingDefendant = entityManager.createQuery(
      "select hd from HearingDefendantDTO hd JOIN FETCH hd.defendant ho where hd.id = :hearingDefendantId",
      HearingDefendantDTO::class.java,
    ).setParameter("hearingDefendantId", hearingDefendantDto.id).resultList

    if (offencesHearingDefendant.isNotEmpty()) {
      hearingDefendant.offences = offencesHearingDefendant.first().offences
    } else {
      hearingDefendant.offences = emptyList()
    }

    if (defendantHearingDefendant.isNotEmpty()) {
      var defendantHearingDefendant = defendantHearingDefendant.first()
      hearingDefendant.defendant = defendantHearingDefendant.defendant
    } else {
      hearingDefendant.defendant = null
    }

    return hearingDefendant
  }

  fun getDynamicOutcomeCountsByState(courtCode: String): Map<String, Int> {
    val query = """
            SELECT
                state,
                COUNT(*)
            FROM (
                SELECT DISTINCT
                    ho.id,
                    ho.state
                FROM hearing_outcome ho
                JOIN hearing_defendant hd
                    ON ho.fk_hearing_defendant_id = hd.id
                JOIN hearing_day hday
                    ON hday.fk_hearing_id = hd.fk_hearing_id
                WHERE hday.court_code = :courtCode
                    AND ho.deleted = false
                    AND hd.deleted = false
            ) x
            GROUP BY state
    """.trimIndent()

    val jpaQuery = entityManager.createNativeQuery(query, "hearing_outcomes_by_state_count_custom")
    jpaQuery.setParameter("courtCode", courtCode)
    return jpaQuery.resultList.map { it as Pair<String, Int> }.associateBy({ it.first }, { it.second })
  }
}
