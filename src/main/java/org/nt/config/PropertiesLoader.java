package org.nt.config;


import org.springframework.boot.context.config.*;
import org.springframework.boot.logging.DeferredLogFactory;
import org.apache.commons.logging.Log;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.File;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public class PropertiesLoader implements ConfigDataLoader<DbPropertiesResource> {
    private final Log log;

    public PropertiesLoader(DeferredLogFactory logFactory) {
        this.log = logFactory.getLog(getClass());
    }

    @Override
    public ConfigData load(ConfigDataLoaderContext context, DbPropertiesResource resource) {
        try {
            // Primary: API Call
            log.info("Fetching DB props from DevSecOps API for: " + resource.getServiceName());
            Map<String, Object> apiProps = fetchFromApi(resource.getServiceName());
            return new ConfigData(List.of(new MapPropertySource("devsecops-api", apiProps)));

        } catch (Exception e) {
            log.warn("API Down. Dropping to backup file for: " + resource.getServiceName());

            ConfigData backup = loadFileBackup(resource.getServiceName());
            if (backup == null && !resource.isOptional()) {
                throw new IllegalStateException("CRITICAL: No API response AND no backup file found for " + resource.getServiceName());
            }
            return backup;
        }
    }


    private Map<String, Object> fetchFromApi(String serviceName) {
        // Build a simple client.
        // You can add timeouts here to ensure the "Firefighter" doesn't hang the startup.


        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(3)) // Don't wait forever
                        .build()
        );


        RestClient restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("http://127.0.0.1:9090")
                .build();

        return restClient.get()
                .uri("/api/devsecops/props/{name}", serviceName)
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                // If the API returns a 4xx or 5xx, this will throw an exception
                // and trigger your "catch" block for the file fallback.
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    log.error("API error: " + response.getBody());
                    throw new RuntimeException("API error: " + response.getStatusCode());
                })
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
    }


    private ConfigData loadFileBackup(String serviceName) {
        // 1. Define your absolute path (could come from an Env Var like BACKUP_CONFIG_PATH)
        String backupDir = System.getProperty("backup.config.path", "/etc/opt/jusan/configs");
        String fullPath = backupDir + "/backup-" + serviceName + ".properties";

        File backupFile = new File(fullPath);

        if (backupFile.exists() && backupFile.canRead()) {
            try {
                // 2. Load the properties using Spring's utility
                Properties props = PropertiesLoaderUtils.loadProperties(new FileSystemResource(backupFile));

                // 3. Wrap it in a PropertySource so the Environment can consume it
                return new ConfigData(List.of(
                        new PropertiesPropertySource("devsecops-backup-file", props)
                ));
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to read existing backup file at " + fullPath, ex);
            }
        }

        // If no file exists, we return null or throw depending on how critical this is
        return null;
    }
}