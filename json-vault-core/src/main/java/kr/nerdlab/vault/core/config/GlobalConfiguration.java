package kr.nerdlab.vault.core.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import kr.nerdlab.vault.core.schema.JsonSchemaFacade;
import kr.nerdlab.vault.core.schema.JsonSchemaFacadeImpl;
import kr.nerdlab.vault.core.schema.dialect.JsonSchemaDialect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.util.HashSet;
import java.util.Set;

@Configuration
public class GlobalConfiguration {
    @Bean
    public ObjectMapper objectMapper() {
        return JsonMapper.builder()
                .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .addModule(new JavaTimeModule())
                .serializationInclusion(JsonInclude.Include.NON_NULL)
                .build();
    }

    @Bean
    public JsonSchemaFacade jsonSchemaFacade(ObjectMapper objectMapper) {
        return new JsonSchemaFacadeImpl(objectMapper, JsonSchemaDialect.DRAFT_7);
    }

    @Value("classpath:serverConfig.json")
    private Resource serverConfigResource;

    @Bean
    public ServerConfig jsonVaultServerConfig(ObjectMapper objectMapper) {
        try (var in = serverConfigResource.getInputStream()) {
            ServerConfig cfg = objectMapper.readValue(in, ServerConfig.class);

            Set<String> seenId = new HashSet<>();
            Set<String> seenPath = new HashSet<>();
            for (var c : cfg.getComponents()) {
                if (!seenId.add(c.getId())) {
                    throw new IllegalStateException("Duplicate component id: " + c.getId());
                }

                if (!seenPath.add(c.getPath())) {
                    throw new IllegalStateException("Duplicate component basePath: " + c.getPath());
                }
            }

            return cfg;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load serverConfig.json from classpath", e);
        }
    }
}
