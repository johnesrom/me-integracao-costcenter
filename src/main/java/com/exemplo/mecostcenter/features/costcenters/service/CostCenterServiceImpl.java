package com.exemplo.mecostcenter.features.costcenters.service;

import com.exemplo.mecostcenter.features.costcenters.dto.CostCenterPayloadDto;
import com.exemplo.mecostcenter.features.costcenters.dto.CostCenterResponseDto;
import com.exemplo.mecostcenter.integration.me.MeRequestClient;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CostCenterServiceImpl implements CostCenterService {

    private static final String MODULE = "costcenters";
    private final MeRequestClient meRequestClient;

    public CostCenterServiceImpl(MeRequestClient meRequestClient) { this.meRequestClient = meRequestClient; }

    @Override
    public CostCenterResponseDto create(CostCenterPayloadDto requestDto) {
        String id = resolveClientCostCenterId(requestDto);
        meRequestClient.send(MODULE, HttpMethod.POST, "/v1/cost-centers", requestDto, id);
        return CostCenterResponseDto.of(id, "SENT", "Cadastro enviado ao ME");
    }

    @Override
    public CostCenterResponseDto update(CostCenterPayloadDto requestDto) {
        String id = resolveClientCostCenterId(requestDto);
        String meId = requestDto.getMeId();
        if (!StringUtils.hasText(meId)) throw new IllegalArgumentException("ID_ME nao informado para update de centro de custo.");
        meRequestClient.send(MODULE, HttpMethod.PUT, "/v1/cost-centers/{clientCostCenterId}", requestDto, id, meId);
        return CostCenterResponseDto.of(meId, "SENT", "Atualizacao enviada ao ME");
    }

    private String resolveClientCostCenterId(CostCenterPayloadDto dto) {
        if (StringUtils.hasText(dto.getClientCostCenterId())) return dto.getClientCostCenterId();
        return dto.getCode();
    }
}
