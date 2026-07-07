package com.exemplo.mecostcenter.features.costcenters.service;

import com.exemplo.mecostcenter.features.costcenters.dto.CostCenterPayloadDto;
import com.exemplo.mecostcenter.features.costcenters.dto.CostCenterResponseDto;

public interface CostCenterService {
    CostCenterResponseDto create(CostCenterPayloadDto requestDto);
    CostCenterResponseDto update(CostCenterPayloadDto requestDto);
}
