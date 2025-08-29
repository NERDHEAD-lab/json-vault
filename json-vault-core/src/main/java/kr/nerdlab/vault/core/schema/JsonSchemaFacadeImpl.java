package kr.nerdlab.vault.core.schema;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.victools.jsonschema.generator.*;
import com.github.victools.jsonschema.module.jackson.JacksonModule;
import com.github.victools.jsonschema.module.jackson.JacksonOption;
import com.github.victools.jsonschema.module.jakarta.validation.JakartaValidationModule;
import com.github.victools.jsonschema.module.jakarta.validation.JakartaValidationOption;
import com.github.victools.jsonschema.module.swagger2.Swagger2Module;
import com.networknt.schema.*;
import kr.nerdlab.vault.core.schema.annotation.SchemaCondition;
import kr.nerdlab.vault.core.schema.annotation.SchemaProperty;
import kr.nerdlab.vault.core.schema.dialect.JsonSchemaDialect;

import java.net.URI;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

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
        SchemaGeneratorConfigBuilder schemaGeneratorConfigBuilder = new SchemaGeneratorConfigBuilder(dialect.victools(), OptionPreset.PLAIN_JSON)
                .with(
                        Option.DEFINITIONS_FOR_ALL_OBJECTS,
//                        Option.DEFINITION_FOR_MAIN_SCHEMA,
                        Option.PLAIN_DEFINITION_KEYS
                )
                .with(new JacksonModule(
                        JacksonOption.RESPECT_JSONPROPERTY_ORDER
                ))
                .with(new JakartaValidationModule(
                        JakartaValidationOption.NOT_NULLABLE_FIELD_IS_REQUIRED,
                        JakartaValidationOption.INCLUDE_PATTERN_EXPRESSIONS
                ))
                .with(new Swagger2Module())
                .withObjectMapper(objectMapper);

        schemaGeneratorConfigBuilder.forTypesInGeneral()
                .withTypeAttributeOverride(new SchemaConditionAttributeOverride());

        SchemaGeneratorConfig config = schemaGeneratorConfigBuilder.build();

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

    static class SchemaConditionAttributeOverride implements TypeAttributeOverrideV2 {

        @Override
        public void overrideTypeAttributes(ObjectNode schemaNode, TypeScope scope, SchemaGenerationContext context) {
            SchemaCondition annotation = scope.getContext().getTypeAnnotationConsideringHierarchy(scope.getType(), SchemaCondition.class);
            if (annotation == null) {
                return;
            }
            ObjectNode conditionParentNode;
            if (schemaNode.has(context.getKeyword(SchemaKeyword.TAG_IF))
                    || schemaNode.has(context.getKeyword(SchemaKeyword.TAG_THEN))
                    || schemaNode.has(context.getKeyword(SchemaKeyword.TAG_ELSE))) {
                // add via allOf to avoid conflicts
                conditionParentNode = schemaNode.withArray(context.getKeyword(SchemaKeyword.TAG_ALLOF)).addObject();
            } else {
                conditionParentNode = schemaNode;
            }

            this.populate(conditionParentNode.putObject(context.getKeyword(SchemaKeyword.TAG_IF)), annotation.ifFulFilled(), context);
            if (annotation.thenExpect().length > 0) {
                ObjectNode thenNode = conditionParentNode.putObject(context.getKeyword(SchemaKeyword.TAG_THEN));
                Stream.of(annotation.thenExpect()).forEach(thenCondition -> this.populate(thenNode, thenCondition, context));
            }
            if (annotation.elseExpect().length > 0) {
                ObjectNode elseNode = conditionParentNode.putObject(context.getKeyword(SchemaKeyword.TAG_ELSE));
                Stream.of(annotation.elseExpect()).forEach(elseCondition -> this.populate(elseNode, elseCondition, context));
            }
        }

        private void populate(ObjectNode node, SchemaProperty propertyAnnotation, SchemaGenerationContext context) {
            // mark reference property as required
            node.withArray(context.getKeyword(SchemaKeyword.TAG_REQUIRED)).add(propertyAnnotation.name());
            // check additional requirement
            ObjectNode propertyNode = this.withObject(
                    this.withObject(node, context.getKeyword(SchemaKeyword.TAG_PROPERTIES)),
                    propertyAnnotation.name());
            if (!Objects.equals(propertyAnnotation.constValue(), "")) {
                propertyNode.put(context.getKeyword(SchemaKeyword.TAG_CONST), propertyAnnotation.constValue());
            } else if (!Objects.equals(propertyAnnotation.pattern(), "")) {
                propertyNode.put(context.getKeyword(SchemaKeyword.TAG_PATTERN), propertyAnnotation.pattern());
            }
        }

        private ObjectNode withObject(ObjectNode node, String keyword) {
            return node.has(keyword) ? (ObjectNode) node.get(keyword) : node.putObject(keyword);
        }
    }
}
