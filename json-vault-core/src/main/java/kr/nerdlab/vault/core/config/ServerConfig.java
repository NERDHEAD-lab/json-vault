package kr.nerdlab.vault.core.config;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.net.URI;
import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(
        title = "Server Configuration",
        description = "Configuration for the JSON Vault server, including default settings and component-specific configurations."
)
//@JsonIgnoreProperties(value = {"$schema"})
public class ServerConfig {
    @Valid
    private Defaults defaults;
    @Valid
    private List<Component> components;

    @AssertTrue
    private boolean isUniqueComponentIds() {
        if (components == null || components.isEmpty()) return true;
        long uniqueCount = components.stream()
                .map(Component::getId)
                .distinct()
                .count();
        return uniqueCount == components.size();
    }

    @AssertTrue
    private boolean isUniqueComponentPaths() {
        if (components == null || components.isEmpty()) return true;
        long uniqueCount = components.stream()
                .map(Component::getPath)
                .distinct()
                .count();
        return uniqueCount == components.size();
    }

    // ---- inner types ---- //

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    @SchemaCondition(
            ifFulFilled = @SchemaProperty(
                    name = "access.ownerOnly",
                    constValue = "true"
            ),
            thenExpect = @SchemaProperty(
                    name = "register.authorizationRequired",
                    constValue = "true"
            )
    )
    public static class Defaults {
        @Valid
        private RegisterConfig register;
        @Valid
        private AccessConfig access;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    @SchemaCondition(
            ifFulFilled = @SchemaProperty(
                    name = "access.ownerOnly",
                    constValue = "true"
            ),
            thenExpect = @SchemaProperty(
                    name = "register.authorizationRequired",
                    constValue = "true"
            )
    )
    public static class Component {
        @Schema(
                description = "Indicates whether this component is active and should be processed by the server."
        )
        @NotNull
        private boolean enabled;
        @Schema(
                description = "A unique identifier for the component",
                example = "user-data"
        )
        @NotBlank
        private String id;
        @Schema(
                description = "A brief description of the component's purpose or functionality.",
                example = "Stores user-related data and preferences."
        )
        private String description;
        @Schema(
                description = "A unique path prefix for accessing this component's data. Must start with a '/' and should not end with a '/' unless it is the root path.",
                example = "/data/user"
        )
        @Pattern(regexp = "^/.*[^/]$|^/$")
        @NotBlank
        private String path;
        @Schema(
                description = """
                        A URI reference to the JSON Schema that defines the structure and validation rules for the data managed by this component.
                        See: https://json-schema.org/
                        """,
                example = "https://example.com/schemas/user-data-schema.json",
                externalDocs = @ExternalDocumentation(
                        description = "JSON Schema Documentation",
                        url = "https://json-schema.org/"
                ),
                format = "uri",
                pattern = "^(https?|file)://.*"
        )
        @NotNull
        private URI schemaRef;

        @Valid
        @Schema(
                description = """
                        Configuration settings related to data registration.
                        
                        For example:
                        - If a component path is `/data/user`,
                          the corresponding registration endpoint is:
                            `POST /data/user`
                        """
        )
        private RegisterConfig register;
        @Schema(
                description = """
                        Configuration settings related to data access.
                        
                        For example:
                        - If a component path is `/data/user`,
                          the corresponding access endpoint is:
                            `GET /data/user/{itemId}`
                        
                        """
        )
        @Valid
        private AccessConfig access;

        @AssertTrue
        private boolean isAllowedSchemaRef() {
            if (this.schemaRef == null) return true;
            String scheme = this.schemaRef.getScheme();
            return "http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme)
                    || "file".equalsIgnoreCase(scheme);
        }

    }

    @Data
    public static class RegisterConfig {
        @Schema(
                description = """
                        Specifies whether user authentication is required to register data.
                        If true, required Authorization header with a valid token must be provided.
                        """,
                defaultValue = "false"
        )
        private boolean authorizationRequired = false;
        @Schema(
                description = """
                        Specifies whether a password is required when registering data.
                        - `ALWAYS`: A password must be provided during registration.
                        - `NEVER`: No password is allowed during registration.
                        - `OPTIONAL`: A password can be provided but is not mandatory.
                        
                        Access (GET) semantics:
                        - The owner (registrant) is ALWAYS EXEMPT from password checks
                          when accessing their own items. Password gates apply only to non-owners.
                        """,
                defaultValue = "OPTIONAL"
        )
        private PasswordRequired passwordRequired = PasswordRequired.OPTIONAL;
        //        private SchemaValidation schemaValidation;
        @Valid
        @Schema(
                description = "Rate limiting configuration for registration requests."
        )
        private RateLimit rateLimit;
    }

    @Data
    public static class AccessConfig {
        @Schema(
                description = """
                        Restricts access to the data when authorization is required.
                        - If true: only the data owner can access it.
                        - If false: any authenticated user can access it.
                        Applies only when `register.authorizationRequired` is true.
                        """,
                defaultValue = "true"
        )
        private boolean ownerOnly = true;
        @Valid
        private RateLimit rateLimit;
    }

    // @formatter:off
    public enum PasswordRequired { ALWAYS, NEVER, OPTIONAL }
    // @formatter:on

    @Data
    public static class RateLimit {
        @Schema(
                description = "Indicates whether rate limiting is enabled for this operation.",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        private boolean enabled;
        @Schema(
                description = "The maximum number of requests allowed within the specified time window.",
                example = "10",
                defaultValue = "10"
        )
        private int requests = 10;
        @Schema(
                description = "The time window in seconds during which the specified number of requests is allowed.",
                example = "60",
                defaultValue = "60"
        )
        private int perSeconds = 60;
    }

}
