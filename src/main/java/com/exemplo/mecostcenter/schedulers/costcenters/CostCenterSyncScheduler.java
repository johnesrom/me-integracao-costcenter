package com.exemplo.mecostcenter.schedulers.costcenters;

import com.exemplo.mecostcenter.exception.MeApiClientException;
import com.exemplo.mecostcenter.features.costcenters.dto.CostCenterPayloadDto;
import com.exemplo.mecostcenter.features.costcenters.dto.CostCenterResponseDto;
import com.exemplo.mecostcenter.features.costcenters.repository.CostCenterSolicitacaoRepository;
import com.exemplo.mecostcenter.features.costcenters.service.CostCenterService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

@Component
@ConditionalOnProperty(prefix = "me.integration.costcenters", name = "enabled", havingValue = "true")
public class CostCenterSyncScheduler {

    private static final Logger log = LoggerFactory.getLogger(CostCenterSyncScheduler.class);
    private static final String ACTION_CREATE = "CREATE";
    private static final String ACTION_UPDATE = "UPDATE";

    private final CostCenterSolicitacaoRepository repository;
    private final CostCenterService service;
    private final ObjectMapper objectMapper;
    private final ExecutorService executorService;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public CostCenterSyncScheduler(
            CostCenterSolicitacaoRepository repository,
            CostCenterService service,
            ObjectMapper objectMapper,
            @Value("${me.integration.costcenters.parallelism:8}") int parallelism
    ) {
        this.repository = repository;
        this.service = service;
        this.objectMapper = objectMapper;
        this.executorService = Executors.newFixedThreadPool(Math.max(1, parallelism));
    }

    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() { runSync("startup"); }

    @Scheduled(cron = "${me.integration.costcenters.cron:0 */5 * * * *}")
    public void sync() { runSync("cron"); }

    private void runSync(String trigger) {
        if (!running.compareAndSet(false, true)) return;
        try {
            List<CostCenterPayloadDto> payloads = repository.findAllForSync();
            log.info("Inicio da integracao de costcenters. trigger={} total={} parallelism={}", trigger, payloads.size(), ((java.util.concurrent.ThreadPoolExecutor) executorService).getCorePoolSize());

            List<CompletableFuture<Void>> futures = payloads.stream()
                    .map(payload -> CompletableFuture.runAsync(() -> processPayload(trigger, payload), executorService))
                    .toList();

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            log.info("Fim da integracao de costcenters. trigger={} total={}", trigger, payloads.size());
        } finally {
            running.set(false);
        }
    }

    private void processPayload(String trigger, CostCenterPayloadDto payload) {
        String action = payload.getSyncAction();
        try {
            log.info("Payload costcenter. trigger={} action={} payload={}", trigger, action, toJson(payload));
            CostCenterResponseDto response = ACTION_UPDATE.equalsIgnoreCase(action) ? service.update(payload) : service.create(payload);
            log.info("Costcenter enviado. trigger={} action={} id={} status={} msg={}", trigger, action, response.getId(), response.getStatus(), response.getMessage());
        } catch (MeApiClientException ex) {
            log.error("Erro ME costcenter. trigger={} action={} status={} body={}", trigger, action, ex.getStatusCode(), ex.getResponseBody());
        } catch (Exception ex) {
            log.error("Falha inesperada no envio de costcenter. trigger={} action={} erro={}", trigger, action, ex.getMessage());
        }
    }

    private String toJson(CostCenterPayloadDto payload) {
        try { return objectMapper.writeValueAsString(payload); }
        catch (JsonProcessingException ex) { return "{\"error\":\"serialize\"}"; }
    }
}
