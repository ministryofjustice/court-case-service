package uk.gov.justice.probation.courtcaseservice.application;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.lang.Nullable;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.reactive.function.client.ServletOAuth2AuthorizedClientExchangeFilterFunction;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;
import uk.gov.justice.probation.courtcaseservice.restclient.RestClientHelper;

import java.util.concurrent.TimeUnit;

@Component
@AllArgsConstructor
@NoArgsConstructor
public class WebClientFactory {
    private static final int DEFAULT_BYTE_BUFFER_SIZE = 262144;

    @Value("${web.client.connect-timeout-ms}")
    private Integer connectTimeoutMs;

    @Value("${web.client.read-timeout-ms}")
    private long readTimeoutMs;

    @Value("${web.client.write-timeout-ms}")
    private long writeTimeoutMs;

    @Value("${community-api.base-url}")
    private String communityApiBaseUrl;

    @Value("${court-case-and-delius-api.base-url}")
    private String probationStatusDetailBaseUrl;

    @Value("${feature.flags.disable-auth:false}")
    private boolean disableAuthentication;
    @Autowired
    private ClientDetails clientDetails;
    @Autowired
    private ClientRegistrationRepository clientRegistrationRepository;

    /**
     * Shared connection pool (Spring-managed singleton bean, see {@link WebClientConfig}) that
     * proactively evicts idle connections. Without this, Reactor Netty's default pool can hand
     * out a connection that the remote peer (or an intermediate load balancer) has already
     * silently closed after its own keep-alive idle timeout, resulting in "Connection reset by
     * peer" errors on the next request.
     */
    @Autowired
    private ConnectionProvider connectionProvider;

    public RestClientHelper buildCommunityRestClientHelper(@Nullable String username) {
        final var webClient = buildWebClient(communityApiBaseUrl, 2 * DEFAULT_BYTE_BUFFER_SIZE, username);
        return new RestClientHelper(webClient, "community-api-client", disableAuthentication);
    }

    public RestClientHelper buildProbationStatusDetailRestClientHelper(@Nullable String username) {
        final var webClient = buildWebClient(probationStatusDetailBaseUrl, DEFAULT_BYTE_BUFFER_SIZE, username);
        return new RestClientHelper(webClient, "court-case-and-delius-api-client", disableAuthentication);
    }

    public WebClient buildWebClient(String baseUrl, int bufferByteCount) {
        return buildWebClient(baseUrl, bufferByteCount, null);
    }

    public WebClient buildWebClient(String baseUrl, int bufferByteCount, @Nullable String username) {
        var oauth2Client = new ServletOAuth2AuthorizedClientExchangeFilterFunction(buildAuthorizedClientManager(username));

        var httpClient = HttpClient.create(connectionProvider)
                .tcpConfiguration(client ->
                        client.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMs)
                                .doOnConnected(conn -> conn
                                        .addHandlerLast(new ReadTimeoutHandler(readTimeoutMs, TimeUnit.MILLISECONDS))
                                        .addHandlerLast(new WriteTimeoutHandler(writeTimeoutMs, TimeUnit.MILLISECONDS))));

        return WebClient
                .builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(bufferByteCount))
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .filter(oauth2Client)
                .build();
    }

    private OAuth2AuthorizedClientManager buildAuthorizedClientManager(@Nullable String username) {

        var tokenResponseClient = new RestClientClientCredentialsTokenResponseClient();
        tokenResponseClient.addParametersConverter(grantRequest -> {
            if (username == null) return new LinkedMultiValueMap<>();
            var params = new LinkedMultiValueMap<String, String>();
            params.add("username", username);
            return params;
        });

        var authorizedClientProvider = OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials(builder ->
                        builder.accessTokenResponseClient(tokenResponseClient))
                .build();

        var authorizedClientManager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                clientRegistrationRepository, new InMemoryOAuth2AuthorizedClientService(clientRegistrationRepository));
        authorizedClientManager.setAuthorizedClientProvider(authorizedClientProvider);

        return authorizedClientManager;
    }
}
