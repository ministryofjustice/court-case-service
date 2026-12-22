SELECT
    h.id AS hearing_id_row,
    h.hearing_id AS hearing_external_id,
    h.court_case_id AS hearing_legacy_court_case_id,
    h.fk_court_case_id AS hearing_fk_court_case_id,
    h.hearing_event_type AS hearing_event_type,
    h.hearing_type AS hearing_type,
    h.list_no AS hearing_list_no,
    h.first_created AS hearing_first_created,
    h.created AS hearing_created,
    h.last_updated AS hearing_last_updated,
    h.created_by AS hearing_created_by,
    h.last_updated_by AS hearing_last_updated_by,
    h.deleted AS hearing_deleted,
    h.version AS hearing_version,

    day.id AS hearing_day_row_id,
    day.fk_hearing_id AS hearing_day_fk_hearing_id,
    day.hearing_day AS hearing_day_date,
    day.hearing_time AS hearing_day_time,
    day.court_code AS hearing_day_court_code,
    day.court_room AS hearing_day_court_room,
    day.created AS hearing_day_created,
    day.last_updated AS hearing_day_last_updated,
    day.created_by AS hearing_day_created_by,
    day.last_updated_by AS hearing_day_last_updated_by,
    day.deleted AS hearing_day_deleted,
    day.version AS hearing_day_version,

    cc.id AS court_case_row_id,
    cc.case_id AS court_case_external_id,
    cc.case_no AS court_case_number,
    cc.urn AS court_case_urn,
    cc.source_type AS court_case_source_type,
    cc.created AS court_case_created,
    cc.last_updated AS court_case_last_updated,
    cc.created_by AS court_case_created_by,
    cc.last_updated_by AS court_case_last_updated_by,
    cc.deleted AS court_case_deleted,
    cc.version AS court_case_version,

    hd.id AS hearing_defendant_row_id,
    hd.fk_hearing_id AS hearing_defendant_fk_hearing_id,
    hd.defendant_id AS hearing_defendant_external_id,
    hd.fk_defendant_id AS hearing_defendant_fk_defendant_id,
    hd.prep_status AS hearing_defendant_prep_status,
    hd.outcome_not_required AS hearing_defendant_outcome_not_required,
    hd.created AS hearing_defendant_created,
    hd.last_updated AS hearing_defendant_last_updated,
    hd.created_by AS hearing_defendant_created_by,
    hd.last_updated_by AS hearing_defendant_last_updated_by,
    hd.deleted AS hearing_defendant_deleted,
    hd.version AS hearing_defendant_version,

    d.id AS defendant_row_id,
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

    od.id AS offender_row_id,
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

    cd.id AS case_defendant_row_id,
    cd.fk_court_case_id AS case_defendant_fk_court_case_id,
    cd.fk_case_defendant_id AS case_defendant_fk_defendant_id,
    cd.created AS case_defendant_created,
    cd.last_updated AS case_defendant_last_updated,
    cd.created_by AS case_defendant_created_by,
    cd.last_updated_by AS case_defendant_last_updated_by,
    cd.deleted AS case_defendant_deleted,
    cd.version AS case_defendant_version,

    doc.id AS document_row_id,
    doc.fk_case_defendant_id AS document_fk_case_defendant_id,
    doc.document_id AS document_id,
    doc.document_name AS document_name,
    doc.created AS document_created,
    doc.last_updated AS document_last_updated,
    doc.created_by AS document_created_by,
    doc.last_updated_by AS document_last_updated_by,
    doc.deleted AS document_deleted,
    doc.version AS document_version,

    hn.id AS hearing_note_row_id,
    hn.hearing_id AS hearing_note_hearing_id,
    hn.fk_hearing_defendant_id AS hearing_note_fk_hearing_defendant_id,
    hn.created_by_uuid AS hearing_note_created_by_uuid,
    hn.note AS hearing_note,
    hn.author AS hearing_note_author,
    hn.draft AS hearing_note_draft,
    hn.legacy AS hearing_note_legacy,
    hn.created AS hearing_note_created,
    hn.last_updated AS hearing_note_last_updated,
    hn.created_by AS hearing_note_created_by,
    hn.last_updated_by AS hearing_note_last_updated_by,
    hn.deleted AS hearing_note_deleted,
    hn.version AS hearing_note_version,

    off.id AS offence_row_id,
    off.fk_hearing_defendant_id AS offence_fk_hearing_defendant_id,
    off.title AS offence_title,
    off.summary AS offence_summary,
    off.act AS offence_act,
    off.sequence AS offence_sequence,
    off.list_no AS offence_list_no,
    off.offence_code AS offence_code,
    off.plea_id AS offence_plea_id,
    off.verdict_id AS offence_verdict_id,
    off.created AS offence_created,
    off.last_updated AS offence_last_updated,
    off.created_by AS offence_created_by,
    off.last_updated_by AS offence_last_updated_by,
    off.deleted AS offence_deleted,
    off.version AS offence_version,

    jr.id AS judicial_result_row_id,
    jr.label AS judicial_result_label,
    jr.is_convicted_result AS judicial_result_is_convicted_result,
    jr.judicial_result_type_id AS judicial_result_type_id,
    jr.offence_id AS judicial_result_offence_id,
    jr.judicial_results_order AS judicial_result_order,
    jr.result_text AS judicial_result_text,
    jr.created AS judicial_result_created,
    jr.last_updated AS judicial_result_last_updated,
    jr.created_by AS judicial_result_created_by,
    jr.last_updated_by AS judicial_result_last_updated_by,
    jr.deleted AS judicial_result_deleted,
    jr.version AS judicial_result_version,

    cm.id AS case_comment_row_id,
    cm.case_id AS case_comment_case_id,
    cm.defendant_id AS case_comment_defendant_id,
    cm.created_by_uuid AS case_comment_created_by_uuid,
    cm.comment AS case_comment,
    cm.author AS case_comment_author,
    cm.is_draft AS case_comment_is_draft,
    cm.legacy AS case_comment_legacy,
    cm.created AS case_comment_created,
    cm.last_updated AS case_comment_last_updated,
    cm.created_by AS case_comment_created_by,
    cm.last_updated_by AS case_comment_last_updated_by,
    cm.deleted AS case_comment_deleted,
    cm.version AS case_comment_version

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
