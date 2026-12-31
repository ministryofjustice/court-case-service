package uk.gov.justice.probation.courtcaseservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import uk.gov.justice.probation.courtcaseservice.jpa.entity.DefendantEntity;
import uk.gov.justice.probation.courtcaseservice.service.DefendantService;

import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Tag(name = "Defendant Resources")
@RestController
public class DefendantController {
    private final DefendantService defendantService;

    @Autowired
    public DefendantController(final DefendantService defendantService) {
        this.defendantService = defendantService;
    }

    @Operation(description = "Looks up a CPR canonical record by ID, then returns all defendant records that match the CPR's defendantIds or cids")
    @GetMapping(value = "/defendant", params = {"id"}, produces = APPLICATION_JSON_VALUE)
    public @ResponseBody ResponseEntity<List<DefendantEntity>> getDefendants(@Valid String id) {
        return ResponseEntity.ok(defendantService.getDefendantsByCprIdentifiers(id));
    }
}
