package com.exemplo.mecostcenter.features.integrationresult.service;

import com.exemplo.mecostcenter.features.integrationresult.dto.IntegrationResultWebhookDto;

public interface IntegrationResultService {
    void process(IntegrationResultWebhookDto webhookDto);
}
