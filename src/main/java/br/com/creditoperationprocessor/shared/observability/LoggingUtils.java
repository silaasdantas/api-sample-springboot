package br.com.creditoperationprocessor.shared.observability;

import org.slf4j.MDC;

public final class LoggingUtils {

    private LoggingUtils() {
    }

    @SuppressWarnings("unused")
    public static void withCorrelationId(String correlationId, Runnable action) {
        if (correlationId == null || correlationId.isBlank()) {
            action.run();
            return;
        }

        try (var ignoredCorrelationId = MDC.putCloseable(CorrelationId.MDC_KEY, correlationId)) {
            action.run();
        }
    }
}
