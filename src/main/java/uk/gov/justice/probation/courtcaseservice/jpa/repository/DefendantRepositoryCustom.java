package uk.gov.justice.probation.courtcaseservice.jpa.repository;

import kotlin.Pair;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Component;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtCaseEntity;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.service.model.CaseSearchSortFields;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class DefendantRepositoryCustom {
    private static final String DEFAULT_CASE_ORDER_BY = " order by cc.id desc ";
    private static final String DEFAULT_NAME_ORDER_BY = " order by similarity (d.defendant_name, :name) desc ";
    private static final String NEXT_HEARING_DATE_ORDER_BY = """
         order by (
             select min(hday2.hearing_day)
             from hearing h2
             join hearing_defendant hd2 on h2.id = hd2.fk_hearing_id
             join hearing_day hday2 on hday2.fk_hearing_id = h2.id
             where h2.fk_court_case_id = cc.id
               and hd2.fk_defendant_id = d.id
               and (hday2.hearing_day > current_date or (hday2.hearing_day = current_date and hday2.hearing_time > localtime))
         ) %s nulls last, cc.id %s
        """;
    private static final String DEFENDANT_SEARCH_FROM_CLAUSE = " from court_case cc " +
        "        join hearing h on cc.id = h.fk_court_case_id " +
        "        join hearing_defendant hd on h.id = hd.fk_hearing_id " +
        "        join defendant d on d.id = hd.fk_defendant_id " +
        "  inner join (select max(h1.id) as max_id, d1.id as did from hearing h1 " +
        "         join court_case cc1 on cc1.id = h1.fk_court_case_id " +
        "         join hearing_defendant hd1  on h1.id = hd1.fk_hearing_id " +
        "         join defendant d1 on d1.id = hd1.fk_defendant_id " +
        "         inner join hearing_day hday1 on hday1.fk_hearing_id = h1.id";

    private static final String DEFENDANT_SEARCH_SELECT =
            "select cc.id, cc.case_id, cc.case_no, cc.created AS ccCreated, cc.created_by AS ccCreatedBy, cc.deleted AS ccDeleted, cc.source_type, cc.urn, cc.last_updated AS ccLastUpdated, cc.last_updated_by AS ccLastUpdatedBy, cc.\"version\" AS ccVersion, " +
                  "d.id as defId, d.defendant_name, d.\"type\", d.\"name\", d.address, d.crn, d.pnc, d.cro, d.date_of_birth, d.sex, d.nationality_1, d.nationality_2, d.created, " +
                  "d.created_by, d.manual_update, d.defendant_id, d.offender_confirmed, d.phone_number, d.person_id, d.fk_offender_id, d.last_updated, d.last_updated_by, d.\"version\", d.deleted, d.tsv_name, d.cpr_uuid, d.c_id ";

    private static String DEFENDANT_SEARCH_GROUPING = " group by d1.id, cc1.id) grouped_cases on h.id = grouped_cases.max_id and d.id = grouped_cases.did ";

    // findDefendantsByUrn only: Hibernate's native-query auto-discovery (search_defendants_result_mapping)
    // resolves every mapped property by a global, case-insensitive column-name search across the *whole*
    // row - not scoped per entity. Both CourtCaseEntity.id and DefendantEntity.id are @Column(name = "ID"),
    // so there is no alias that lets both entities resolve their own distinct identifier from one row:
    // aliasing one away (e.g. "defId") leaves it unmatched and Hibernate silently misbinds it to the
    // other entity's "id" column, while aliasing both to "id" causes a hard
    // NonUniqueDiscoveredSqlAliasException. So the SELECT here is trimmed to just the two primary keys,
    // and getPagedResultForUrnSearch() resolves the real, correctly-identified managed entities via JPA.
    private static final String DEFENDANT_IDS_SEARCH_SELECT = "select cc.id, d.id as defId ";

    @PersistenceContext
    private EntityManager entityManager;
    public Page<Pair<CourtCaseEntity, DefendantEntity>> findDefendantsByCrn(String crn, Pageable pageable, String courtCode,
                                                                            CaseSearchSortFields sortBy, Direction order) {

        String COURT_FILTER_FROM = (!courtCode.isBlank()) ? " and hday1.court_code = :courtCode" : "";

        String CRN_SEARCH_FROM = DEFENDANT_SEARCH_FROM_CLAUSE + " join offender off on off.id = d1.fk_offender_id " + " where upper(off.crn) = upper(:crn) " + COURT_FILTER_FROM + DEFENDANT_SEARCH_GROUPING;

        var query = entityManager.createNativeQuery(
            DEFENDANT_SEARCH_SELECT + CRN_SEARCH_FROM + getOrderByClause(sortBy, order, DEFAULT_CASE_ORDER_BY),
            "search_defendants_result_mapping");

        query.setParameter("crn", crn);

        var countQuery = entityManager.createNativeQuery("select count(*) " + CRN_SEARCH_FROM);

        if (!courtCode.isBlank()) {
            query.setParameter("courtCode", courtCode);
            countQuery.setParameter("courtCode", courtCode);
        }
        
        countQuery.setParameter("crn", crn);

        return getPagedResult(pageable, query, countQuery);
    }

    public Page<Pair<CourtCaseEntity, DefendantEntity>> findDefendantsByName(String tsQueryString, String name, Pageable pageable, String courtCode,
                                                                             CaseSearchSortFields sortBy, Direction order) {

        String COURT_FILTER_FROM = (!courtCode.isBlank()) ? " and hday1.court_code = :courtCode" : "";

        String NAME_SEARCH_FROM = DEFENDANT_SEARCH_FROM_CLAUSE + " where d1.tsv_name @@ to_tsquery('simple', :tsQueryString) " + COURT_FILTER_FROM + DEFENDANT_SEARCH_GROUPING;

        String NAME_SEARCH_QUERY = DEFENDANT_SEARCH_SELECT + NAME_SEARCH_FROM + getOrderByClause(sortBy, order, DEFAULT_NAME_ORDER_BY);

        var query = entityManager.createNativeQuery(NAME_SEARCH_QUERY, "search_defendants_result_mapping");

        query.setParameter("tsQueryString", tsQueryString);
        setParameterIfPresent(query, NAME_SEARCH_QUERY, "name", name);

        var countQuery = entityManager.createNativeQuery("select count(*) " + NAME_SEARCH_FROM );

        if (!courtCode.isBlank()) {
            query.setParameter("courtCode", courtCode);
            countQuery.setParameter("courtCode", courtCode);
        }

        countQuery.setParameter("tsQueryString", tsQueryString);

        return getPagedResult(pageable, query, countQuery);
    }

    public Page<Pair<CourtCaseEntity, DefendantEntity>> findDefendantsByUrn(String urn, Pageable pageable, String courtCode,
                                                                            CaseSearchSortFields sortBy, Direction order) {

        String COURT_FILTER_FROM = (!courtCode.isBlank()) ? " and hday1.court_code = :courtCode" : "";

        String URN_SEARCH_FROM = DEFENDANT_SEARCH_FROM_CLAUSE + " where upper(cc1.urn) = upper(:urn) " + COURT_FILTER_FROM  + DEFENDANT_SEARCH_GROUPING;

        var query = entityManager.createNativeQuery(
            DEFENDANT_IDS_SEARCH_SELECT + URN_SEARCH_FROM + getOrderByClause(sortBy, order, DEFAULT_CASE_ORDER_BY));

        query.setParameter("urn", urn);

        var countQuery = entityManager.createNativeQuery("select count(*) " + URN_SEARCH_FROM);

        if (!courtCode.isBlank()) {
            query.setParameter("courtCode", courtCode);
            countQuery.setParameter("courtCode", courtCode);
        }

        countQuery.setParameter("urn", urn);

        return getPagedResultForUrnSearch(pageable, query, countQuery);
    }

    public Page<Pair<CourtCaseEntity, DefendantEntity>> findDefendantsByPnc(String pnc, Pageable pageable, String courtCode,
                                                                            CaseSearchSortFields sortBy, Direction order) {

        String COURT_FILTER_FROM = (!courtCode.isBlank()) ? " and hday1.court_code = :courtCode" : "";

        String PNC_SEARCH_FROM = DEFENDANT_SEARCH_FROM_CLAUSE + " where upper(d1.pnc) = upper(:pnc) " + COURT_FILTER_FROM  + DEFENDANT_SEARCH_GROUPING;

        var query = entityManager.createNativeQuery(
            DEFENDANT_SEARCH_SELECT + PNC_SEARCH_FROM + getOrderByClause(sortBy, order, DEFAULT_CASE_ORDER_BY),
            "search_defendants_result_mapping");

        query.setParameter("pnc", pnc);

        var countQuery = entityManager.createNativeQuery("select count(*) " + PNC_SEARCH_FROM);

        if (!courtCode.isBlank()) {
            query.setParameter("courtCode", courtCode);
            countQuery.setParameter("courtCode", courtCode);
        }

        countQuery.setParameter("pnc", pnc);

        return getPagedResult(pageable, query, countQuery);
    }

    @NotNull
    private static PageImpl<Pair<CourtCaseEntity, DefendantEntity>> getPagedResult(Pageable pageable, Query query, Query countQuery) {

        query.setFirstResult(pageable.getPageNumber() * pageable.getPageSize());
        query.setMaxResults(pageable.getPageSize());

        List<Object[]> result = query.getResultList();
        var courtCases = result.stream()
            .map(objects -> new Pair<>((CourtCaseEntity)objects[0], (DefendantEntity)objects[1])).collect(Collectors.toList());

        int count = ((Long) countQuery.getSingleResult()).intValue();

        return new PageImpl<>(courtCases, pageable, count);
    }

    // findDefendantsByUrn only: the native query above now returns only the two primary keys
    // (cc.id, d.id). Resolve the real managed entities in two batched lookups (rather than one
    // entityManager.find() per row) so the number of extra queries stays constant regardless of page
    // size, then reassemble pairs in the original row order.
    @NotNull
    private PageImpl<Pair<CourtCaseEntity, DefendantEntity>> getPagedResultForUrnSearch(Pageable pageable, Query query, Query countQuery) {

        query.setFirstResult(pageable.getPageNumber() * pageable.getPageSize());
        query.setMaxResults(pageable.getPageSize());

        List<Object[]> result = query.getResultList();

        List<Long> courtCaseIds = result.stream().map(row -> ((Number) row[0]).longValue()).distinct().toList();
        List<Long> defendantIds = result.stream().map(row -> ((Number) row[1]).longValue()).distinct().toList();

        Map<Long, CourtCaseEntity> courtCasesById = findCourtCasesByIds(courtCaseIds)
            .collect(Collectors.toMap(CourtCaseEntity::getId, Function.identity()));
        Map<Long, DefendantEntity> defendantsById = findDefendantsByIds(defendantIds)
            .collect(Collectors.toMap(DefendantEntity::getId, Function.identity()));

        var courtCases = result.stream()
            .map(row -> new Pair<>(
                courtCasesById.get(((Number) row[0]).longValue()),
                defendantsById.get(((Number) row[1]).longValue())))
            .collect(Collectors.toList());

        int count = ((Long) countQuery.getSingleResult()).intValue();

        return new PageImpl<>(courtCases, pageable, count);
    }

    // CourtCaseEntity.caseMarkers is annotated @LazyCollection(LazyCollectionOption.FALSE), which
    // forces Hibernate to eagerly load it with a *separate* SELECT per court case (collections can't
    // be folded into the owning entity's own row). Left-joining it here fetches it for the whole
    // batch in one query instead of one extra round trip per distinct court case.
    private Stream<CourtCaseEntity> findCourtCasesByIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return Stream.empty();
        }
        return entityManager.createQuery(
                "select distinct c from CourtCaseEntity c left join fetch c.caseMarkers where c.id in :ids", CourtCaseEntity.class)
            .setParameter("ids", ids)
            .getResultList()
            .stream();
    }

    // DefendantEntity.caseDefendant is a @OneToOne(mappedBy=...) and CaseDefendantEntity.documents
    // is a @OneToMany(fetch = EAGER) - both eager by default, and both require a *separate* SELECT
    // per entity unless explicitly joined, since Hibernate can't fold the inverse side of a OneToOne
    // (or a collection) into the owning entity's own SELECT. Left-joining them here fetches
    // everything needed in a single query instead of triggering per-defendant/per-case-defendant
    // round trips (an N+1 that was previously masked by the duplicate-defendant identity bug).
    private Stream<DefendantEntity> findDefendantsByIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return Stream.empty();
        }
        return entityManager.createQuery(
                "select distinct d from DefendantEntity d " +
                    "left join fetch d.offender " +
                    "left join fetch d.caseDefendant cd " +
                    "left join fetch cd.courtCase " +
                    "left join fetch cd.documents " +
                    "where d.id in :ids", DefendantEntity.class)
            .setParameter("ids", ids)
            .getResultList()
            .stream();
    }

    private static String getOrderByClause(CaseSearchSortFields sortBy, Direction order, String defaultOrderBy) {
        if (sortBy == null) {
            return defaultOrderBy;
        }

        var direction = order == null ? Direction.ASC.name() : order.name();

        return switch (sortBy) {
            case NEXT_HEARING_DATE -> NEXT_HEARING_DATE_ORDER_BY.formatted(direction, direction);
        };
    }

    private static void setParameterIfPresent(Query query, String sql, String parameterName, Object value) {
        if (sql.contains(":" + parameterName)) {
            query.setParameter(parameterName, value);
        }
    }
}
