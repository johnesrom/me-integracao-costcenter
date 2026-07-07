package com.exemplo.mecostcenter.features.authentication.service;

import com.exemplo.mecostcenter.config.MeApiProperties;
import com.exemplo.mecostcenter.exception.MeApiClientException;
import com.exemplo.mecostcenter.features.authentication.dto.AuthTokenRequestDto;
import com.exemplo.mecostcenter.features.authentication.dto.AuthTokenResponseDto;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Service
public class AuthenticationServiceImpl implements AuthenticationService {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationServiceImpl.class);
    private static final long DEFAULT_TOKEN_TTL_SECONDS = 300L;

    private final WebClient meWebClient;
    private final MeApiProperties meApiProperties;
    private volatile CachedToken cachedToken;

    public AuthenticationServiceImpl(WebClient meWebClient, MeApiProperties meApiProperties) {
        this.meWebClient = meWebClient;
        this.meApiProperties = meApiProperties;
    }

    @Override
    public String getValidBearerToken() {
        CachedToken snapshot = this.cachedToken;
        if (snapshot != null && Instant.now().isBefore(snapshot.expiresAt())) return snapshot.bearerToken();
        synchronized (this) {
            snapshot = this.cachedToken;
            if (snapshot != null && Instant.now().isBefore(snapshot.expiresAt())) return snapshot.bearerToken();
            return requestAndCacheToken();
        }
    }

    @Override
    public synchronized String refreshBearerToken() { return requestAndCacheToken(); }

    private String requestAndCacheToken() {
        AuthTokenRequestDto request = new AuthTokenRequestDto(meApiProperties.getClientId(), meApiProperties.getClientSecret());
        try {
            AuthTokenResponseDto response = meWebClient.post().uri("/v1/auth/tokens").bodyValue(request).retrieve().bodyToMono(AuthTokenResponseDto.class).block();
            if (response == null || !StringUtils.hasText(response.getAccessToken())) {
                throw new IllegalStateException("Resposta de autenticacao invalida: token nao retornado");
            }
            long expiresIn = response.getExpiresIn() == null ? DEFAULT_TOKEN_TTL_SECONDS : response.getExpiresIn();
            long adjusted = Math.max(expiresIn - meApiProperties.getTokenSkewSeconds(), 1L);
            String bearer = response.getAccessToken().startsWith("Bearer ") ? response.getAccessToken() : "Bearer " + response.getAccessToken();
            this.cachedToken = new CachedToken(bearer, Instant.now().plusSeconds(adjusted));
            log.info("Token do ME atualizado com sucesso. Expira em {} segundos.", adjusted);
            return bearer;
        } catch (WebClientResponseException ex) {
            throw new MeApiClientException(ex.getStatusCode().value(), ex.getResponseBodyAsString());
        } catch (Exception ex) {
            throw new IllegalStateException("Falha ao autenticar na API do Mercado Eletronico", ex);
        }
    }

    private record CachedToken(String bearerToken, Instant expiresAt) {}
}
