package com.exemplo.mecostcenter.features.costcenters.repository;

import com.exemplo.mecostcenter.features.costcenters.dto.CostCenterPayloadDto;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CostCenterSolicitacaoRepository {

    private static final Logger log = LoggerFactory.getLogger(CostCenterSolicitacaoRepository.class);

    private static final String SQL = """
            SELECT
                TMP.ID_ME AS \"meId\",
                CASE
                    WHEN TMP.ID_SOLUS IS NULL THEN 'CREATE'
                    WHEN TMP.RESEND = 'S'
                         AND TRIM(TMP.STATUS_CODE) IN ('201', '200')
                         AND TMP.ID_ME IS NOT NULL THEN 'UPDATE'
                    WHEN TMP.RESEND = 'S'
                         AND (
                             TMP.STATUS_CODE IS NULL
                             OR TRIM(TMP.STATUS_CODE) NOT IN ('201', '200')
                         ) THEN 'CREATE'
                END AS \"syncAction\",
                TO_CHAR(v.CLIENTCOSTCENTERID) AS \"clientCostCenterId\",
                TO_CHAR(V.CODE) AS \"code\",
                V.DESCRIPTION AS \"description\",
                V.ISDEACTIVATED AS \"isDeactivated\",
                V.AREALLBUSINESSORGANIZATIONSINCLUDED AS \"areAllBusinessOrganizationsIncluded\",
                V.AREALLLEDGERSINCLUDED AS \"areAllLedgersIncluded\",
                V.AREALLSERVICEORDERSINCLUDED AS \"areAllServiceOrdersIncluded\"
            FROM SOLUS.VW_LEVE_ME_CCUSTO V
            LEFT JOIN SOLUS.LEVE_ME_API_COSTCENTER TMP
                ON TMP.ID_SOLUS = TO_CHAR(V.CLIENTCOSTCENTERID)
            WHERE TMP.ID_SOLUS IS NULL OR TMP.RESEND = 'S'
            """;

    private final JdbcTemplate jdbcTemplate;

    public CostCenterSolicitacaoRepository(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    public List<CostCenterPayloadDto> findAllForSync() {
        log.info("Lendo centros de custo para sync.");
        return jdbcTemplate.query(SQL, (rs, rowNum) -> {
            CostCenterPayloadDto dto = new CostCenterPayloadDto();
            dto.setMeId(rs.getString("meId"));
            dto.setSyncAction(rs.getString("syncAction"));
            dto.setClientCostCenterId(rs.getString("clientCostCenterId"));
            dto.setCode(rs.getString("code"));
            dto.setDescription(rs.getString("description"));
            dto.setIsDeactivated(toBoolean(rs.getObject("isDeactivated")));
            dto.setAreAllBusinessOrganizationsIncluded(toBoolean(rs.getObject("areAllBusinessOrganizationsIncluded")));
            dto.setAreAllLedgersIncluded(toBoolean(rs.getObject("areAllLedgersIncluded")));
            dto.setAreAllServiceOrdersIncluded(toBoolean(rs.getObject("areAllServiceOrdersIncluded")));
            return dto;
        });
    }

    private Boolean toBoolean(Object value) {
        if (value == null) return null;
        if (value instanceof Boolean b) return b;
        if (value instanceof Number n) return n.intValue() != 0;
        String t = value.toString().trim();
        if ("1".equals(t) || "Y".equalsIgnoreCase(t) || "S".equalsIgnoreCase(t) || "TRUE".equalsIgnoreCase(t)) return Boolean.TRUE;
        if ("0".equals(t) || "N".equalsIgnoreCase(t) || "FALSE".equalsIgnoreCase(t)) return Boolean.FALSE;
        return Boolean.parseBoolean(t);
    }
}
