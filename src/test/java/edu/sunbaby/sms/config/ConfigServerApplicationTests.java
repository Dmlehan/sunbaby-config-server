package edu.sunbaby.sms.config;

import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests verifying Git-backed Config Server resolution and Actuator health probes.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerApplicationTests {

    @TempDir
    static Path tempGitRepoDir;

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void registerGitRepoProperties(DynamicPropertyRegistry registry) throws Exception {
        Path configRepoDir = tempGitRepoDir.resolve("config-repo");
        Files.createDirectories(configRepoDir);
        Files.copy(
                Path.of("config-repo", "application.yml"),
                configRepoDir.resolve("application.yml"));
        Files.copy(
                Path.of("config-repo", "sunbaby-eureka-server.yml"),
                configRepoDir.resolve("sunbaby-eureka-server.yml"));
        Files.copy(
                Path.of("config-repo", "sunbaby-api-gateway.yml"),
                configRepoDir.resolve("sunbaby-api-gateway.yml"));

        try (Git git = Git.init().setInitialBranch("main").setDirectory(tempGitRepoDir.toFile()).call()) {
            git.add().addFilepattern(".").call();
            git.commit().setMessage("test: seed config-repo")
                    .setAuthor("Test", "test@sunbaby.edu")
                    .call();
        }

        registry.add("spring.cloud.config.server.git.uri", () -> tempGitRepoDir.toUri().toString());
        registry.add("spring.cloud.config.server.git.default-label", () -> "main");
        registry.add("spring.cloud.config.server.git.search-paths", () -> "config-repo");
        registry.add("spring.cloud.config.server.git.clone-on-start", () -> "true");
    }

    @Test
    void actuatorHealthAndReadinessShouldBeUp() throws IOException, InterruptedException {
        HttpResponse<String> health = get("/actuator/health");
        assertThat(health.statusCode()).isEqualTo(200);
        assertThat(health.body()).contains("\"status\":\"UP\"");

        HttpResponse<String> readiness = get("/actuator/health/readiness");
        assertThat(readiness.statusCode()).isEqualTo(200);
        assertThat(readiness.body()).contains("\"status\":\"UP\"");
    }

    @Test
    void shouldServeEurekaAndGatewayConfigurationFromGitRepo() throws IOException, InterruptedException {
        HttpResponse<String> eurekaConfig = get("/sunbaby-eureka-server/default");
        assertThat(eurekaConfig.statusCode()).isEqualTo(200);
        assertThat(eurekaConfig.body()).contains("sunbaby-eureka-server");
        assertThat(eurekaConfig.body()).contains("8761");

        HttpResponse<String> gatewayConfig = get("/sunbaby-api-gateway/default");
        assertThat(gatewayConfig.statusCode()).isEqualTo(200);
        assertThat(gatewayConfig.body()).contains("sunbaby-api-gateway");
        assertThat(gatewayConfig.body()).contains("lb://sunbaby-student-service");
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET()
                .build();
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
