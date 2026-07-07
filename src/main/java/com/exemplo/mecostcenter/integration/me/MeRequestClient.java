package com.exemplo.mecostcenter.integration.me;

import com.exemplo.mecostcenter.exception.MeApiClientException;
import com.exemplo.mecostcenter.features.authentication.service.AuthenticationService;
import com.exemplo.mecostcenter.features.integrationresult.model.IntegrationResultRecord;
import com.exemplo.mecostcenter.features.integrationresult.service.IntegrationResultPersistenceService;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Component
public class MeRequestClient {

    private static final Logger log = LoggerFactory.getLogger(MeRequestClient.class);
    private static final String X_ME_CORRELATION_ID = "X-ME-CORRELATION-ID";

    private final AuthenticationService authenticationService;
    private final WebClient meWebClient;
    private final IntegrationResultPersistenceService persistenceService;

    public MeRequestClient(AuthenticationService authenticationService, WebClient meWebClient, IntegrationResultPersistenceService persistenceService) {
        this.authenticationService = authenticationService;
        this.meWebClient = meWebClient;
        this.persistenceService = persistenceService;
    }

    public String send(String module, HttpMethod method, String uri, Object payload, String meCorrelationId, Object... uriVariables) {
        String bearerToken = authenticationService.getValidBearerToken();
        persistSendTimestamp(module, meCorrelationId);

        try {
            WebClient.RequestBodySpec request = meWebClient.method(method)
                    .uri(uri, uriVariables)
                    .header(HttpHeaders.AUTHORIZATION, bearerToken);
            if (StringUtils.hasText(meCorrelationId)) request.header(X_ME_CORRELATION_ID, meCorrelationId);

            String responseBody = request.bodyValue(payload).retrieve().bodyToMono(String.class).block();
            log.info("Resposta recebida do ME. module={} uri={} body={}", module, uri, responseBody);
            return responseBody;
        } catch (WebClientResponseException ex) {
            persistErrorResult(module, meCorrelationId, ex.getStatusCode().value(), ex.getResponseBodyAsString());
            throw new MeApiClientException(ex.getStatusCode().value(), ex.getResponseBodyAsString());
        } catch (Exception ex) {
            persistErrorResult(module, meCorrelationId, 500, ex.getMessage());
            throw new IllegalStateException("Falha de comunicacao com o Mercado Eletronico", ex);
        }
    }

    private void persistErrorResult(String module, String correlationId, Integer statusCode, String message) {
        if (!StringUtils.hasText(correlationId)) return;
        String resource = mapModuleToResource(module);
        if (!persistenceService.supports(resource)) return;
        persistenceService.persist(resource, new IntegrationResultRecord(correlationId, null, statusCode, "ERROR", message, null, null));
    }

    private void persistSendTimestamp(String module, String correlationId) {
        if (!StringUtils.hasText(correlationId)) return;
        String resource = mapModuleToResource(module);
        if (!persistenceService.supports(resource)) return;
        persistenceService.persist(resource, new IntegrationResultRecord(correlationId, null, null, "PENDING", null, Instant.now(), null));
    }

    private String mapModuleToResource(String module) {
        if (!StringUtils.hasText(module)) return "";
        String normalized = module.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "costcenters", "costcenter", "cost-centers", "cost-center" -> "costcenter";
            default -> normalized;
        };
    }
}
