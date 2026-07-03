package br.com.silas.creditoperationprocessor.shared.observability;

import org.slf4j.MDC;

public final class LoggingUtils {

    private LoggingUtils() {
    }

    public static void withCorrelationId(String correlationId, Runnable action) {
        if (correlationId == null || correlationId.isBlank()) {
            action.run();
            return;
        }

        try (var ignored = MDC.putCloseable(CorrelationId.MDC_KEY, correlationId)) {
            action.run();
        }
    }
}
