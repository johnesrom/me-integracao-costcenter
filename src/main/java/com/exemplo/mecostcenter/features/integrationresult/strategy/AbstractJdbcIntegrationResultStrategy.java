package com.exemplo.mecostcenter.features.integrationresult.strategy;

import com.exemplo.mecostcenter.exception.InvalidWebhookPayloadException;
import com.exemplo.mecostcenter.features.integrationresult.model.IntegrationResultRecord;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.sql.Types;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.util.StringUtils;

public abstract class AbstractJdbcIntegrationResultStrategy implements IntegrationResultStrategy {

    private final JdbcTemplate jdbcTemplate;
    private final String resource;
    private final String tableName;

    protected AbstractJdbcIntegrationResultStrategy(JdbcTemplate jdbcTemplate, String resource, String tableName) {
        this.jdbcTemplate = jdbcTemplate;
        this.resource = resource;
        this.tableName = tableName;
    }

    @Override
    public String resource() { return resource; }

    @Override
    public void persist(IntegrationResultRecord record) {
        BigDecimal idSolus = toRequiredNumber(record.correlationId(), "correlationId");
        String idMe = (record.statusCode() != null && record.statusCode() == 201 && StringUtils.hasText(record.identifier()) && !"0".equals(record.identifier().trim()))
                ? fit(record.identifier(), 100) : null;
        String statusCode = fit(record.statusCode() == null ? null : String.valueOf(record.statusCode()), 100);
        String status = fit(resolveStatus(record.status(), record.statusCode()), 30);
        String message = fit(record.message(), 200);
        Timestamp sentAt = record.sentAt() == null ? null : Timestamp.from(record.sentAt());
        Timestamp webhookAt = record.webhookReceivedAt() == null ? null : Timestamp.from(record.webhookReceivedAt());
        Timestamp effectiveSentAt = sentAt != null ? sentAt : webhookAt;

        String sql = """
                MERGE INTO %s target
                USING (SELECT ? AS ID_SOLUS, ? AS ID_ME, ? AS STATUS_CODE, ? AS STATUS, ? AS MESSAGE, ? AS SENT_AT, ? AS WEBHOOK_RECEIVED_AT FROM DUAL) source
                ON (target.ID_SOLUS = source.ID_SOLUS)
                WHEN MATCHED THEN
                    UPDATE SET
                        target.ID_ME = COALESCE(source.ID_ME, target.ID_ME),
                        target.STATUS_CODE = COALESCE(source.STATUS_CODE, target.STATUS_CODE),
                        target.STATUS = COALESCE(source.STATUS, target.STATUS),
                        target.MESSAGE = COALESCE(source.MESSAGE, target.MESSAGE),
                        target.SENT_AT = COALESCE(target.SENT_AT, source.SENT_AT),
                        target.WEBHOOK_RECEIVED_AT = COALESCE(source.WEBHOOK_RECEIVED_AT, target.WEBHOOK_RECEIVED_AT),
                        target.RESEND = 'N'
                WHEN NOT MATCHED THEN
                    INSERT (ID_SOLUS, ID_ME, STATUS_CODE, STATUS, MESSAGE, SENT_AT, WEBHOOK_RECEIVED_AT)
                    VALUES (source.ID_SOLUS, source.ID_ME, source.STATUS_CODE, source.STATUS, source.MESSAGE, source.SENT_AT, source.WEBHOOK_RECEIVED_AT)
                """.formatted(tableName);

        jdbcTemplate.update(sql,
                new Object[]{idSolus, idMe, statusCode, status, message, effectiveSentAt, webhookAt},
                new int[]{Types.NUMERIC, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.TIMESTAMP, Types.TIMESTAMP});
    }

    private BigDecimal toRequiredNumber(String value, String fieldName) {
        if (!StringUtils.hasText(value)) throw new InvalidWebhookPayloadException("Campo obrigatorio ausente no payload: " + fieldName);
        try { return new BigDecimal(value.trim()); }
        catch (NumberFormatException ex) { throw new InvalidWebhookPayloadException("Campo " + fieldName + " invalido para coluna NUMBER: " + value); }
    }

    private String resolveStatus(String status, Integer statusCode) {
        if (StringUtils.hasText(status)) return status.trim();
        if (statusCode == null) return "PENDING";
        return (statusCode >= 200 && statusCode < 300) ? "SUCCESS" : "ERROR";
    }

    private String fit(String value, int maxLength) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim();
        return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength);
    }
}
