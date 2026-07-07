package com.exemplo.mecostcenter.features.costcenters.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor(staticName = "of")
public class CostCenterResponseDto {
    private String id;
    private String status;
    private String message;
}
