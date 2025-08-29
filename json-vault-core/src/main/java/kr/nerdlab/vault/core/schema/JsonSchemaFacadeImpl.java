package kr.nerdlab.vault.core.schema;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.victools.jsonschema.generator.*;
import com.github.victools.jsonschema.module.jackson.JacksonModule;
import com.github.victools.jsonschema.module.jakarta.validation.JakartaValidationModule;
import com.github.victools.jsonschema.module.jakarta.validation.JakartaValidationOption;
import com.github.victools.jsonschema.module.swagger2.Swagger2Module;
import com.networknt.schema.*;
import kr.nerdlab.vault.core.schema.dialect.JsonSchemaDialect;

import java.net.URI;
import java.util.Set;
import java.util.function.Consumer;

public class JsonSchemaFacadeImpl implements JsonSchemaFacade {
    private final String[] KEY_PRIORITIES = new String[]{
            "$id", "$schema", "title", "description", "type", "properties", "items", "required", "additionalProperties"
    };

    private final ObjectMapper objectMapper;

    // generator
    private final SchemaGenerator schemaGenerator;

    // validator
    private final JsonSchemaFactory factory;
    private final SchemaValidatorsConfig cfg;
    private final Consumer<ExecutionContext> executionCustomizer = (executionContext) -> {
        ;
        // Custom processing can be done here if needed
    };

    public JsonSchemaFacadeImpl(ObjectMapper objectMapper, JsonSchemaDialect dialect) {
        this.objectMapper = objectMapper;
        SchemaGeneratorConfig config = new SchemaGeneratorConfigBuilder(dialect.victools(), OptionPreset.PLAIN_JSON)
                .with(
                        Option.DEFINITIONS_FOR_ALL_OBJECTS,
//                        Option.DEFINITION_FOR_MAIN_SCHEMA,
                        Option.PLAIN_DEFINITION_KEYS
                )
                .with(new JacksonModule())
                .with(new JakartaValidationModule(
                        JakartaValidationOption.NOT_NULLABLE_FIELD_IS_REQUIRED,
                        JakartaValidationOption.INCLUDE_PATTERN_EXPRESSIONS
                ))
                .with(new Swagger2Module())
                .withObjectMapper(objectMapper)
                .build();

        this.schemaGenerator = new SchemaGenerator(config);
        this.factory = JsonSchemaFactory.builder(JsonSchemaFactory.getInstance(dialect.networknt()))
                .enableSchemaCache(true) // TODO: cache option configurable
                .build();

        SchemaValidatorsConfig.Builder builder = SchemaValidatorsConfig.builder();
        this.cfg = builder.build();
    }

    @Override
    public JsonNode generateSchema(Class<?> clazz) {
        ObjectNode jsonNodes = schemaGenerator.generateSchema(clazz);
        return reorderSchemaProperties(jsonNodes);
    }

    @Override
    public void validateJsonData(URI schemaURI, JsonNode jsonData) throws JsonSchemaValidationException {
        JsonSchema jsonSchema = factory.getSchema(SchemaLocation.of(schemaURI.toString()), cfg);

        Set<ValidationMessage> assertions = jsonSchema.validate(jsonData, executionCustomizer);
        if (!assertions.isEmpty()) {
            throw new JsonSchemaValidationException(assertions);
        }
    }


    private JsonNode reorderSchemaProperties(JsonNode schemaNode) {
        if (schemaNode.isObject()) {
            var objectMapper = new ObjectMapper();
            var reorderedNode = objectMapper.createObjectNode();

            for (String key : KEY_PRIORITIES) {
                if (schemaNode.has(key)) {
                    reorderedNode.set(key, schemaNode.get(key));
                }
            }

            schemaNode.fieldNames().forEachRemaining(fieldName -> {
                if (!reorderedNode.has(fieldName)) {
                    reorderedNode.set(fieldName, schemaNode.get(fieldName));
                }
            });

            return reorderedNode;
        } else if (schemaNode.isArray()) {
            var arrayNode = objectMapper.createArrayNode();
            for (JsonNode item : schemaNode) {
                arrayNode.add(reorderSchemaProperties(item));
            }
            return arrayNode;
        } else {
            return schemaNode;
        }
    }
}
