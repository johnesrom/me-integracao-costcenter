package com.exemplo.mecostcenter.features.integrationresult.strategy;

import com.exemplo.mecostcenter.features.integrationresult.model.IntegrationResultRecord;

public interface IntegrationResultStrategy {
    String resource();
    void persist(IntegrationResultRecord record);
}
