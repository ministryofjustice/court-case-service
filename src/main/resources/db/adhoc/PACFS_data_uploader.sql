SELECT
    h.id AS hearing__id,
    h.hearing_id AS hearing__hearing_id,
    h.court_case_id AS hearing__court_case_id,
    h.fk_court_case_id AS hearing__fk_court_case_id,
    h.hearing_event_type AS hearing__hearing_event_type,
    h.hearing_type AS hearing__hearing_type,
    h.list_no AS hearing__list_no,
    h.first_created AS hearing__first_created,
    h.created AS hearing__created,
    h.last_updated AS hearing__last_updated,
    h.created_by AS hearing__created_by,
    h.last_updated_by AS hearing__last_updated_by,
    h.deleted AS hearing__deleted,
    h.version AS hearing__version,
    h.fk_hearing_outcome AS hearing__fk_hearing_outcome,
    h.fk_court_case_id_remove AS hearing__fk_court_case_id_remove,

    day.id AS hearing_day__id,
    day.fk_hearing_id AS hearing_day__fk_hearing_id,
    day.hearing_day AS hearing_day__hearing_day,
    day.hearing_time AS hearing_day__hearing_time,
    day.court_code AS hearing_day__court_code,
    day.court_room AS hearing_day__court_room,
    day.created AS hearing_day__created,
    day.last_updated AS hearing_day__last_updated,
    day.created_by AS hearing_day__created_by,
    day.last_updated_by AS hearing_day__last_updated_by,
    day.deleted AS hearing_day__deleted,
    day.version AS hearing_day__version,

    cc.id AS court_case__id,
    cc.case_id AS court_case__case_id,
    cc.case_no AS court_case__case_no,
    cc.urn AS court_case__urn,
    cc.source_type AS court_case__source_type,
    cc.created AS court_case__created,
    cc.last_updated AS court_case__last_updated,
    cc.created_by AS court_case__created_by,
    cc.last_updated_by AS court_case__last_updated_by,
    cc.deleted AS court_case__deleted,
    cc.version AS court_case__version,

    hd.id AS hearing_defendant__id,
    hd.fk_hearing_id AS hearing_defendant__fk_hearing_id,
    hd.defendant_id AS hearing_defendant__defendant_id,
    hd.fk_defendant_id AS hearing_defendant__fk_defendant_id,
    hd.prep_status AS hearing_defendant__prep_status,
    hd.outcome_not_required AS hearing_defendant__outcome_not_required,
    hd.created AS hearing_defendant__created,
    hd.last_updated AS hearing_defendant__last_updated,
    hd.created_by AS hearing_defendant__created_by,
    hd.last_updated_by AS hearing_defendant__last_updated_by,
    hd.deleted AS hearing_defendant__deleted,
    hd.version AS hearing_defendant__version,

    d.id AS defendant__id,
    d.fk_offender_id AS defendant__fk_offender_id,
    d.crn AS defendant__crn,
    d.defendant_id AS defendant__defendant_id,
    d.defendant_name AS defendant__defendant_name,
    d.name AS defendant__name,
    d.type AS defendant__type,
    d.address AS defendant__address,
    d.pnc AS defendant__pnc,
    d.cro AS defendant__cro,
    d.date_of_birth AS defendant__date_of_birth,
    d.sex AS defendant__sex,
    d.nationality_1 AS defendant__nationality_1,
    d.nationality_2 AS defendant__nationality_2,
    d.manual_update AS defendant__manual_update,
    d.offender_confirmed AS defendant__offender_confirmed,
    d.phone_number AS defendant__phone_number,
    d.person_id AS defendant__person_id,
    d.cpr_uuid AS defendant__cpr_uuid,
    d.c_id AS defendant__c_id,
    d.tsv_name AS defendant__tsv_name,
    d.created AS defendant__created,
    d.last_updated AS defendant__last_updated,
    d.created_by AS defendant__created_by,
    d.last_updated_by AS defendant__last_updated_by,
    d.deleted AS defendant__deleted,
    d.version AS defendant__version,

    od.id AS offender__id,
    od.crn AS offender__crn,
    od.pnc AS offender__pnc,
    od.cro AS offender__cro,
    od.probation_status AS offender__probation_status,
    od.awaiting_psr AS offender__awaiting_psr,
    od.breach AS offender__breach,
    od.pre_sentence_activity AS offender__pre_sentence_activity,
    od.suspended_sentence_order AS offender__suspended_sentence_order,
    od.previously_known_termination_date AS offender__previously_known_termination_date,
    od.created AS offender__created,
    od.last_updated AS offender__last_updated,
    od.created_by AS offender__created_by,
    od.last_updated_by AS offender__last_updated_by,
    od.deleted AS offender__deleted,
    od.version AS offender__version,

    cd.id AS case_defendant__id,
    cd.fk_court_case_id AS case_defendant__fk_court_case_id,
    cd.fk_case_defendant_id AS case_defendant__fk_case_defendant_id,
    cd.created AS case_defendant__created,
    cd.last_updated AS case_defendant__last_updated,
    cd.created_by AS case_defendant__created_by,
    cd.last_updated_by AS case_defendant__last_updated_by,
    cd.deleted AS case_defendant__deleted,
    cd.version AS case_defendant__version,

    doc.id AS case_defendant_documents__id,
    doc.fk_case_defendant_id AS case_defendant_documents__fk_case_defendant_id,
    doc.document_id AS case_defendant_documents__document_id,
    doc.document_name AS case_defendant_documents__document_name,
    doc.created AS case_defendant_documents__created,
    doc.last_updated AS case_defendant_documents__last_updated,
    doc.created_by AS case_defendant_documents__created_by,
    doc.last_updated_by AS case_defendant_documents__last_updated_by,
    doc.deleted AS case_defendant_documents__deleted,
    doc.version AS case_defendant_documents__version,

    hn.id AS hearing_notes__id,
    hn.hearing_id AS hearing_notes__hearing_id,
    hn.fk_hearing_defendant_id AS hearing_notes__fk_hearing_defendant_id,
    hn.created_by_uuid AS hearing_notes__created_by_uuid,
    hn.note AS hearing_notes__note,
    hn.author AS hearing_notes__author,
    hn.draft AS hearing_notes__draft,
    hn.legacy AS hearing_notes__legacy,
    hn.created AS hearing_notes__created,
    hn.last_updated AS hearing_notes__last_updated,
    hn.created_by AS hearing_notes__created_by,
    hn.last_updated_by AS hearing_notes__last_updated_by,
    hn.deleted AS hearing_notes__deleted,
    hn.version AS hearing_notes__version,

    off.id AS offence__id,
    off.fk_hearing_defendant_id AS offence__fk_hearing_defendant_id,
    off.title AS offence__title,
    off.summary AS offence__summary,
    off.act AS offence__act,
    off.sequence AS offence__sequence,
    off.list_no AS offence__list_no,
    off.offence_code AS offence__offence_code,
    off.plea_id AS offence__plea_id,
    off.verdict_id AS offence__verdict_id,
    off.created AS offence__created,
    off.last_updated AS offence__last_updated,
    off.created_by AS offence__created_by,
    off.last_updated_by AS offence__last_updated_by,
    off.deleted AS offence__deleted,
    off.version AS offence__version,

    jr.id AS judicial_result__id,
    jr.label AS judicial_result__label,
    jr.is_convicted_result AS judicial_result__is_convicted_result,
    jr.judicial_result_type_id AS judicial_result__judicial_result_type_id,
    jr.offence_id AS judicial_result__offence_id,
    jr.judicial_results_order AS judicial_result__judicial_results_order,
    jr.result_text AS judicial_result__result_text,
    jr.created AS judicial_result__created,
    jr.last_updated AS judicial_result__last_updated,
    jr.created_by AS judicial_result__created_by,
    jr.last_updated_by AS judicial_result__last_updated_by,
    jr.deleted AS judicial_result__deleted,
    jr.version AS judicial_result__version,

    cm.id AS case_comments__id,
    cm.case_id AS case_comments__case_id,
    cm.defendant_id AS case_comments__defendant_id,
    cm.created_by_uuid AS case_comments__created_by_uuid,
    cm.comment AS case_comments__comment,
    cm.author AS case_comments__author,
    cm.is_draft AS case_comments__is_draft,
    cm.legacy AS case_comments__legacy,
    cm.created AS case_comments__created,
    cm.last_updated AS case_comments__last_updated,
    cm.created_by AS case_comments__created_by,
    cm.last_updated_by AS case_comments__last_updated_by,
    cm.deleted AS case_comments__deleted,
    cm.version AS case_comments__version

FROM courtcaseservice.hearing AS h

JOIN courtcaseservice.hearing_day AS day
    ON day.fk_hearing_id = h.id
   AND day.hearing_day >= DATE '2026-01-01'
   AND day.hearing_day < DATE '2026-02-01'

LEFT JOIN courtcaseservice.court_case AS cc
    ON cc.id = h.fk_court_case_id

LEFT JOIN courtcaseservice.hearing_defendant AS hd
    ON hd.fk_hearing_id = h.id

LEFT JOIN courtcaseservice.defendant AS d
    ON d.id = hd.fk_defendant_id

LEFT JOIN courtcaseservice.offender AS od
    ON od.id = d.fk_offender_id

LEFT JOIN courtcaseservice.case_defendant AS cd
    ON cd.fk_court_case_id = cc.id
   AND cd.fk_case_defendant_id = d.id

LEFT JOIN courtcaseservice.case_defendant_documents AS doc
    ON doc.fk_case_defendant_id = cd.id

LEFT JOIN courtcaseservice.hearing_notes AS hn
    ON hn.fk_hearing_defendant_id = hd.id

LEFT JOIN courtcaseservice.offence AS off
    ON off.fk_hearing_defendant_id = hd.id

LEFT JOIN courtcaseservice.judicial_result AS jr
    ON jr.offence_id = off.id

LEFT JOIN courtcaseservice.case_comments AS cm
    ON cm.case_id = cc.case_id
   AND cm.defendant_id = hd.defendant_id

ORDER BY h.hearing_id;
