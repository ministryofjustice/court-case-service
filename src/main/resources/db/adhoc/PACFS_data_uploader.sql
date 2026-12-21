SELECT
    h.id AS hearing_row_id,
    h.hearing_id AS hearing_id,

    d.id AS defendant_id,
    d.fk_offender_id AS defendant_fk_offender_id,
    d.crn AS defendant_crn,
    d.defendant_id AS defendant_external_id,
    d.defendant_name AS defendant_name,
    d.name AS defendant_name_properties,
    d.type AS defendant_type,
    d.address AS defendant_address,
    d.pnc AS defendant_pnc,
    d.cro AS defendant_cro,
    d.date_of_birth AS defendant_date_of_birth,
    d.sex AS defendant_sex,
    d.nationality_1 AS defendant_nationality_1,
    d.nationality_2 AS defendant_nationality_2,
    d.manual_update AS defendant_manual_update,
    d.offender_confirmed AS defendant_offender_confirmed,
    d.phone_number AS defendant_phone_number,
    d.person_id AS defendant_person_id,
    d.cpr_uuid AS defendant_cpr_uuid,
    d.c_id AS defendant_c_id,
    d.tsv_name AS defendant_tsv_name,
    d.created AS defendant_created,
    d.last_updated AS defendant_last_updated,
    d.created_by AS defendant_created_by,
    d.last_updated_by AS defendant_last_updated_by,
    d.deleted AS defendant_deleted,
    d.version AS defendant_version,

    od.id AS offender_id,
    od.crn AS offender_crn,
    od.pnc AS offender_pnc,
    od.cro AS offender_cro,
    od.probation_status AS offender_probation_status,
    od.awaiting_psr AS offender_awaiting_psr,
    od.breach AS offender_breach,
    od.pre_sentence_activity AS offender_pre_sentence_activity,
    od.suspended_sentence_order AS offender_suspended_sentence_order,
    od.previously_known_termination_date AS offender_previously_known_termination_date,
    od.created AS offender_created,
    od.last_updated AS offender_last_updated,
    od.created_by AS offender_created_by,
    od.last_updated_by AS offender_last_updated_by,
    od.deleted AS offender_deleted,
    od.version AS offender_version,

    doc.document_id AS document_id,
    doc.document_name AS document_name,
    doc.created AS document_created,
    doc.last_updated AS document_last_updated,
    doc.deleted AS document_deleted,

    cc.urn AS court_case_urn,
    cc.created AS court_case_created,
    cc.last_updated AS court_case_last_updated,
    cc.deleted AS court_case_deleted,

    hd.defendant_id AS hearing_defendant_defendant_id,
    hd.created AS hearing_defendant_created,
    hd.last_updated AS hearing_defendant_last_updated,
    hd.deleted AS hearing_defendant_deleted,

    hn.note AS hearing_note,
    hn.created AS hearing_note_created,
    hn.last_updated AS hearing_note_last_updated,
    hn.deleted AS hearing_note_deleted,

    jr.is_convicted_result AS is_convicted_result,
    jr.judicial_results_order AS judicial_results_order,
    jr.offence_id AS judicial_result_offence_id,
    jr.created AS judicial_result_created,
    jr.last_updated AS judicial_result_last_updated,
    jr.deleted AS judicial_result_deleted,

    off.summary AS offence_summary,
    off.title AS offence_title,
    off.offence_code AS offence_code,
    off.deleted AS offence_deleted,

    cm.case_id AS case_comment_case_id,
    cm.comment AS case_comment,
    cm.created AS case_comment_created,
    cm.last_updated AS case_comment_last_updated,
    cm.deleted AS case_comment_deleted

FROM courtcaseservice.hearing AS h

JOIN (
    SELECT DISTINCT day.fk_hearing_id
    FROM courtcaseservice.hearing_day AS day
    WHERE day.hearing_day >= DATE '2026-01-01'
      AND day.hearing_day < DATE '2026-02-01'
) AS matching_days
    ON matching_days.fk_hearing_id = h.id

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