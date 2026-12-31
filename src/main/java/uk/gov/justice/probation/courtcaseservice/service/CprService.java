package uk.gov.justice.probation.courtcaseservice.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import uk.gov.justice.probation.courtcaseservice.restclient.CprServiceClient;
import uk.gov.justice.probation.courtcaseservice.restclient.cprseervice.CprDefendant;



@Service
@Slf4j
@AllArgsConstructor(onConstructor_ = @Autowired)
public class CprService {

    private final CprServiceClient cprServiceClient;

    public Mono<CprDefendant> getCprDefendant(String id) {
        if (id.length() < 10) {
            return cprServiceClient.getCprCanonicalRecordByLibraId(id);
        } else {
            return cprServiceClient.getCprCanonicalRecordByCommonPlatformId(id);
        }
    }


}
