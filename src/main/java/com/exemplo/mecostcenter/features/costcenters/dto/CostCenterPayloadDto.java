package com.exemplo.mecostcenter.features.costcenters.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

@Data
public class CostCenterPayloadDto {
    @JsonIgnore
    private String meId;
    @JsonIgnore
    private String syncAction;
    private String clientCostCenterId;
    private String code;
    private String description;
    private Boolean isDeactivated;
    private Boolean areAllBusinessOrganizationsIncluded;
    private Boolean areAllLedgersIncluded;
    private Boolean areAllServiceOrdersIncluded;
}
