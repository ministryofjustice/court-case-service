package uk.gov.justice.probation.courtcaseservice.restclient;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServletOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import uk.gov.justice.probation.courtcaseservice.restclient.cprseervice.CprDefendant;
import uk.gov.justice.probation.courtcaseservice.restclient.exception.CprCanonicalRecordNotFoundException;

import java.nio.charset.StandardCharsets;

@Component
@Slf4j
public class CprServiceClient {
    @Value("${cpr-service.disable-authentication:false}")
    private Boolean disableAuthentication;

    private final WebClient webClient;

    public CprServiceClient(@Qualifier("personRecordServiceWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    public Mono<CprDefendant> getCprCanonicalRecordByCommonPlatformId(String defendantId) {
        final String path = String.format("/person/commonplatform/%s", defendantId);
        return getCprRecord(path, defendantId);
    }

    public Mono<CprDefendant> getCprCanonicalRecordByLibraId(String cId) {
        final String path = String.format("/person/libra/%s", cId);
        return getCprRecord(path, cId);
    }

    private Mono<CprDefendant> getCprRecord(String path, String identifier) {
        return get(path)
            .retrieve()
            .onStatus(HttpStatusCode::isError, (clientResponse) -> handleGetError(clientResponse, identifier))
            .bodyToMono(CprDefendant.class)
            .onErrorResume(CprCanonicalRecordNotFoundException.class, (e) -> Mono.empty());
    }

    WebClient.RequestHeadersSpec<?> get(String path) {
        final WebClient.RequestHeadersSpec<?> spec = webClient
            .get()
            .uri(uriBuilder -> {
                uriBuilder.path(path);
                return uriBuilder.build();
            })
            .accept(MediaType.APPLICATION_JSON);

        return addSpecAuthAttribute(spec, path);
    }

    WebClient.RequestHeadersSpec<?> addSpecAuthAttribute(WebClient.RequestHeadersSpec<?> spec, String path) {
        if (disableAuthentication) {
            return spec;
        }
        return spec.attributes(ServletOAuth2AuthorizedClientExchangeFilterFunction.clientRegistrationId("person-record-search-client"));
    }

    private Mono<? extends Throwable> handleGetError(ClientResponse clientResponse, String identifier) {
        final HttpStatusCode httpStatusCode = clientResponse.statusCode();
        if (HttpStatus.NOT_FOUND.equals(httpStatusCode)) {
            log.info("Failed to get cpr canonical record for identifier {}", identifier);
            return Mono.error(new CprCanonicalRecordNotFoundException(identifier));
        }
        else if(HttpStatus.UNAUTHORIZED.equals(httpStatusCode) || HttpStatus.FORBIDDEN.equals(httpStatusCode)) {
            log.error("HTTP status {} failed to GET the cpr canonical record from cpr service", httpStatusCode);
        }
        throw WebClientResponseException.create(httpStatusCode.value(),
            httpStatusCode.toString(),
            clientResponse.headers().asHttpHeaders(),
            clientResponse.toString().getBytes(),
            StandardCharsets.UTF_8);
    }
}
