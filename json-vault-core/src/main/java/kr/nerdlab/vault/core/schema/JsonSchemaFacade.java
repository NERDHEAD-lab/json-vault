package kr.nerdlab.vault.core.schema;

import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;

public interface JsonSchemaFacade {
    JsonNode generateSchema(Class<?> clazz);

    void validateJsonData(URI schemaURI, JsonNode jsonData) throws JsonSchemaValidationException;
}
