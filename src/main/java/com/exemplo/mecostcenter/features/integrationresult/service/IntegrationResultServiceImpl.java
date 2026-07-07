package com.exemplo.mecostcenter.features.integrationresult.service;

import com.exemplo.mecostcenter.exception.InvalidWebhookPayloadException;
import com.exemplo.mecostcenter.features.integrationresult.dto.IntegrationResultWebhookDto;
import com.exemplo.mecostcenter.features.integrationresult.model.IntegrationResultRecord;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class IntegrationResultServiceImpl implements IntegrationResultService {

    private final IntegrationResultPersistenceService persistenceService;

    public IntegrationResultServiceImpl(IntegrationResultPersistenceService persistenceService) {
        this.persistenceService = persistenceService;
    }

    @Override
    public void process(IntegrationResultWebhookDto webhookDto) {
        if (!"integration.result".equalsIgnoreCase(webhookDto.getTopic())) {
            throw new InvalidWebhookPayloadException("Topico invalido para esta rota: " + webhookDto.getTopic());
        }
        IntegrationResultWebhookDto.DataPayload data = webhookDto.getData();
        persistenceService.persist(data.getResource(), new IntegrationResultRecord(
                data.getCorrelationId(), data.getIdentifier(), data.getStatusCode(), data.getStatus(), data.getMessage(), null, Instant.now()
        ));
    }
}
