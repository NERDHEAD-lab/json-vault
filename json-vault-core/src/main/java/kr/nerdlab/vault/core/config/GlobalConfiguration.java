package kr.nerdlab.vault.core.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.Validator;
import kr.nerdlab.vault.core.schema.JsonSchemaFacade;
import kr.nerdlab.vault.core.schema.JsonSchemaFacadeImpl;
import kr.nerdlab.vault.core.schema.dialect.JsonSchemaDialect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

@Configuration
public class GlobalConfiguration {
    private static final Logger log = LoggerFactory.getLogger(GlobalConfiguration.class);
    private final Validator validator;

    public GlobalConfiguration(Validator validator) {
        this.validator = validator;
    }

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

            for (ServerConfig.Component c : cfg.getComponents()) {
                if (c.getRegister() == null) {
                    c.setRegister(cfg.getDefaults().getRegister());
                } else {
                    objectMapper.updateValue(cfg.getDefaults().getRegister(), c.getRegister());
                }

                if (c.getAccess() == null) {
                    c.setAccess(cfg.getDefaults().getAccess());
                } else {
                    objectMapper.updateValue(cfg.getDefaults().getAccess(), c.getAccess());
                }
            }

            // validate using jakarta.validation
            var violations = validator.validate(cfg);
            if (!violations.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (var v : violations) {
                    sb.append(v.getPropertyPath()).append(" ").append(v.getMessage()).append("; ");
                }
                throw new IllegalStateException("Invalid serverConfig.json: " + sb);
            }


            log.info("ServerConfig loaded: {} components", cfg.getComponents() != null ? cfg.getComponents().size() : 0);
            return cfg;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load serverConfig.json from classpath", e);
        }
    }
}
