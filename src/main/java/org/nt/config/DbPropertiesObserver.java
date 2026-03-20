package org.nt.config;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class DbPropertiesObserver {
    private static final Log log = LogFactory.getLog(DbPropertiesObserver.class);

    private final String[] args;
    private final RestClient restClient;
    private final ConfigurableApplicationContext context;
    private String lastConfigHash;

    public DbPropertiesObserver(ConfigurableApplicationContext context, ApplicationArguments applicationArguments) {
        this.context = context;
        // Use the same factory settings as your loader for consistency
        this.restClient = RestClient.builder()
                .baseUrl("https://your-devsecops-provider.com")
                .build();
        this.args = applicationArguments.getSourceArgs();
    }

    @Scheduled(fixedRateString = "${config.monitor.interval:60000}") // Default 1 minute
    public void monitorRemoteConfig() {
        try {
            String serviceName = "devsecops-service"; // Or pull from Environment
            String currentJson = restClient.get()
                    .uri("/api/devsecops/props/{name}", serviceName)
                    .retrieve()
                    .body(String.class);

            if (currentJson != null) {
                String currentHash = generateHash(currentJson);

                if (lastConfigHash == null) {
                    lastConfigHash = currentHash; // Initial state
                } else if (!lastConfigHash.equals(currentHash)) {
                    log.info("Detected change in DevSecOps API. Triggering restart...");
                    restartApplication();
                }
            }
        } catch (Exception e) {
            log.warn("DevSecOps API health check failed: " + e.getMessage());
        }
    }

    private void restartApplication() {
        // Find the main class by looking for the @SpringBootApplication annotation
        Map<String, Object> annotatedBeans = context.getBeansWithAnnotation(SpringBootApplication.class);
        Class<?> mainClass = annotatedBeans.values().iterator().next().getClass();

        // Important: If it's a proxy, get the real class
        if (mainClass.getName().contains("$$")) {
            mainClass = mainClass.getSuperclass();
        }

        final Class<?> finalMainClass = mainClass;

        Thread restartThread = new Thread(() -> {
            log.info("Restarting application: " + finalMainClass.getName());
            context.close();
            SpringApplication.run(finalMainClass, args);
        });

        restartThread.setDaemon(false);
        restartThread.start();
    }

    private String generateHash(String input) {
        return DigestUtils.md5DigestAsHex(input.getBytes());
    }
}