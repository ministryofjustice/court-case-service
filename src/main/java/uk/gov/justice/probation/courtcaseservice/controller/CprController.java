package uk.gov.justice.probation.courtcaseservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import uk.gov.justice.probation.courtcaseservice.restclient.cprseervice.CprDefendant;
import uk.gov.justice.probation.courtcaseservice.service.CprService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Tag(name = "Court Case Search Resources")
@RestController
public class CprController {
    private final CprService cprService;

    @Autowired
    public CprController(final CprService cprService) {
        this.cprService = cprService;
    }

    @Operation(description = "Gets defendant record by ID from CPR")
    @GetMapping(value = "/cpr", params = {"id"}, produces = APPLICATION_JSON_VALUE)
    public @ResponseBody Mono<CprDefendant> searchCases(@Valid String id) {
        return cprService.getCprDefendant(id);
    }
}
