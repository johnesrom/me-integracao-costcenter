package com.exemplo.mecostcenter.features.integrationresult.service;

import com.exemplo.mecostcenter.features.integrationresult.model.IntegrationResultRecord;

public interface IntegrationResultPersistenceService {
    void persist(String resource, IntegrationResultRecord record);
    boolean supports(String resource);
}
