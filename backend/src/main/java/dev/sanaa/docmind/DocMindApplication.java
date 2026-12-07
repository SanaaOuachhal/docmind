package dev.sanaa.docmind;

import dev.sanaa.docmind.config.DocMindProperties;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import java.util.Map;

@SpringBootApplication
@EnableConfigurationProperties(DocMindProperties.class)
@OpenAPIDefinition(info = @Info(
        title = "DocMind API",
        version = "0.1.0",
        description = "Retrieval-augmented document assistant. Upload documents, then ask questions with cited passages."
))
public class DocMindApplication {

    public static void main(String[] args) {
        String mode = System.getenv("DOCMIND_AI_MODE");
        boolean profileAlreadySet = System.getProperty("spring.profiles.active") != null
                || System.getenv("SPRING_PROFILES_ACTIVE") != null;
        if (mode != null && !mode.isBlank() && !profileAlreadySet) {
            System.setProperty("spring.profiles.active", mode.trim());
        }
        SpringApplication application = new SpringApplication(DocMindApplication.class);
        application.setDefaultProperties(Map.of("spring.profiles.default", "fallback"));
        application.run(args);
    }
}
