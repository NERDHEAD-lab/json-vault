package kr.nerdlab.vault.core.schema;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import kr.nerdlab.vault.core.schema.dialect.JsonSchemaDialect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JsonSchemaFacadeImplTest {
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void generate_and_validate_ok(@TempDir Path tmp) throws Exception {
        var facade = new JsonSchemaFacadeImpl(objectMapper, JsonSchemaDialect.DRAFT_2020_12);

        JsonNode schema = facade.generateSchema(UserPayload.class);
        File schemaFile = writeSchemaJson(tmp, schema);

        JsonNode ok = objectMapper.readTree("""
            {"id":"%s","age":20}
        """.formatted(UUID.randomUUID()));

        assertDoesNotThrow(() ->
                facade.validateJsonData(schemaFile.toURI(), ok)
        );
    }

    @Test
    void validate_should_throw_on_violations(@TempDir Path tmp) throws Exception {
        var facade = new JsonSchemaFacadeImpl(objectMapper, JsonSchemaDialect.DRAFT_2020_12);

        JsonNode schema = facade.generateSchema(UserPayload.class);
        File schemaFile = writeSchemaJson(tmp, schema);

        // id 누락 + 음수 age
        JsonNode bad = objectMapper.readTree("""
            {"age": -1}
        """);

        JsonSchemaValidationException ex = assertThrows(
                JsonSchemaValidationException.class,
                () -> facade.validateJsonData(schemaFile.toURI(), bad)
        );

        assertFalse(ex.getErrors().isEmpty());
    }

    private static File writeSchemaJson(Path dir, JsonNode node) throws Exception {
        File f = dir.resolve("schema.json").toFile();
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(f, node);
        return f;
    }


    public static class UserPayload {
        @NotNull
        public String id;

        @Min(0)
        public Integer age;
    }
}