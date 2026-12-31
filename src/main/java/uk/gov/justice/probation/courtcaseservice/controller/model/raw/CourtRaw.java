package uk.gov.justice.probation.courtcaseservice.controller.model.raw;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 1:1 mirror of {@code uk.gov.justice.probation.courtcaseservice.jpa.entity.CourtEntity} (table {@code COURT}),
 * including its generated primary key and audit columns, all of which are hidden on the real entity via
 * {@code @JsonIgnore}. Unlike {@code uk.gov.justice.probation.courtcaseservice.controller.model.HearingDayDetail},
 * every column is present here even when the value is {@code null}.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@Builder
public class CourtRaw {
    public static final String TABLE = "COURT";

    @Builder.Default
    private final String table = TABLE;

    private final Long id;
    private final String name;
    private final String courtCode;

    private final LocalDateTime created;
    private final LocalDateTime lastUpdated;
    private final String createdBy;
    private final String lastUpdatedBy;
    private final boolean deleted;
    private final int version;
}
