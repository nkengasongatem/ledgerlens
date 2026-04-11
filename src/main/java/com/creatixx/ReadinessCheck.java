package com.creatixx;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

import com.creatixx.invoice.control.DocumentAssistant;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * MicroProfile Health readiness check for the Document Assistant service.
 * 
 * <p>This health check verifies that the AI document assistant service is fully operational
 * and ready to handle requests. It performs an actual test query to ensure the entire
 * pipeline (embedding generation, vector search, and LLM response) is functioning correctly.</p>
 * 
 * <p>The health check is exposed at the {@code /q/health/ready} endpoint and is typically
 * used by container orchestration platforms (like Kubernetes) to determine if the service
 * is ready to receive traffic.</p>
 * 
 * <p><strong>Health Check Strategy:</strong> Issues a simple test question to the AI service
 * and verifies that a non-empty response is returned.</p>
 * 
 * @author atem.nkengasong
 * @version 1.0.0
 * @see DocumentAssistant
 */
@Readiness
@ApplicationScoped
public class ReadinessCheck implements HealthCheck {

    @Inject
    DocumentAssistant documentAssistant;

    @Override
    public HealthCheckResponse call() {
       try {
            // Test the AI service with a simple question
            String response = documentAssistant.answerQuestion("Hello, are you working?");
            return HealthCheckResponse.named("document-assistant")
                    .status(response != null && !response.trim().isEmpty())
                    .withData("status", "healthy")
                    .withData("service", "LedgerLens")
                    .withData("timestamp", System.currentTimeMillis())
                    .build();

        } catch (Exception e) {
            return HealthCheckResponse.named("document-assistant")
                    .down()
                    .withData("reason", "The AI service failed to respond")
                    .withData("error", e.getMessage())
                    .build();
        }
    }
}