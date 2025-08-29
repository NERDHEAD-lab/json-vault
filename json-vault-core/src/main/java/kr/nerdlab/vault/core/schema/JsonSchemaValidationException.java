package kr.nerdlab.vault.core.schema;

import com.networknt.schema.ValidationMessage;

import java.io.Serial;
import java.util.*;
import java.util.stream.Collectors;

public class JsonSchemaValidationException extends Exception {
    @Serial
    private static final long serialVersionUID = 1L;
    private final List<ErrorItem> errors;

    protected JsonSchemaValidationException(Set<ValidationMessage> errors) {
        super(buildMessage(errors));
        this.errors = errors.stream()
                .map(ErrorItem::from)
                .collect(Collectors.toList());
    }

    public List<ErrorItem> getErrors() {
        return errors;
    }

    private static String buildMessage(Set<ValidationMessage> errors) {
        String head = "JSON schema validation failed (" + errors.size() + ")";
        String sample = errors.stream().limit(3)
                .map(ValidationMessage::getMessage)
                .collect(Collectors.joining("; "));
        return !errors.isEmpty() ? head + ": " + sample + (errors.size() > 3 ? " ..." : "") : head;
    }


    public record ErrorItem(
            String instanceLocation,
            String code,
            String message,
            String schemaLocation,
            String property,
            Map<String, Object> details
    ) {
        public static ErrorItem from(ValidationMessage vm) {
            String instanceLocation = vm.getInstanceLocation() != null ? vm.getInstanceLocation().toString() : null;
            String schemaLocation = vm.getSchemaLocation() != null ? vm.getSchemaLocation().toString() : null;
            Map<String, Object> details = vm.getDetails() != null ? vm.getDetails() : Map.of();

            return new ErrorItem(
                    instanceLocation,
                    vm.getCode(),
                    vm.getMessage(),
                    schemaLocation,
                    vm.getProperty(),
                    details
            );
        }
    }
}
