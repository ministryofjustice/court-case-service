package uk.gov.justice.probation.courtcaseservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import uk.gov.justice.probation.courtcaseservice.controller.model.DefendantCourtCaseDetail;
import uk.gov.justice.probation.courtcaseservice.service.DefendantCourtCaseService;

import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Tag(name = "Defendant Resources")
@RestController
public class DefendantCourtCaseController {
    private final DefendantCourtCaseService defendantCourtCaseService;

    @Autowired
    public DefendantCourtCaseController(final DefendantCourtCaseService defendantCourtCaseService) {
        this.defendantCourtCaseService = defendantCourtCaseService;
    }

    @Operation(description = "Looks up a CPR canonical record by ID, finds all defendant records that match the CPR's " +
        "defendantIds or cids, then returns all court case, hearing, offence, plea, verdict and judicial result " +
        "information associated with those defendants")
    @GetMapping(value = "/defendant/court-cases", params = {"id"}, produces = APPLICATION_JSON_VALUE)
    public @ResponseBody ResponseEntity<List<DefendantCourtCaseDetail>> getDefendantCourtCases(@Valid String id) {
        return ResponseEntity.ok(defendantCourtCaseService.getDefendantCourtCases(id));
    }
}
