package kr.nerdlab.vault.core.config;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonMerge;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import kr.nerdlab.vault.core.schema.annotation.SchemaCondition;
import kr.nerdlab.vault.core.schema.annotation.SchemaProperty;
import lombok.Data;

import java.net.URI;
import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonPropertyOrder({"defaults", "components"})
@Schema(
        title = "Server Configuration",
        description = "Configuration for the JSON Vault server, including default settings and component-specific configurations."
)
//@JsonIgnoreProperties(value = {"$schema"})
public class ServerConfig {
    @Valid
    @Schema(
            description = """
                    Default settings that serve as fallbacks for all components.
                    If a component does not define certain fields in its own `register` or `access`
                    configuration, the values from this section will be used instead.
                    """
    )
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
    @JsonPropertyOrder({"register", "access"})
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

        @AssertTrue
        private boolean isOwnerOnlyRequiresAuth() {
            if (access == null) return true;
            if (access.isOwnerOnly()) {
                if (register == null) return false;
                return register.isAuthorizationRequired();
            }
            return true;
        }
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonPropertyOrder({"enabled", "id", "description", "path", "schemaRef", "register", "access"})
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
                        
                        If this section is omitted or individual fields are not set,
                        the corresponding values from `defaults.register` will be applied.
                        
                        For example:
                        - If a component path is `/data/user`,
                          the corresponding registration endpoint is:
                            `POST /data/user`
                        """
        )
        @JsonMerge
        private RegisterConfig register;
        @Valid
        @Schema(
                description = """
                        Configuration settings related to data access.
                        
                        If this section is omitted or individual fields are not set,
                        the corresponding values from `defaults.access` will be applied.
                        
                        For example:
                        - If a component path is `/data/user`,
                          the corresponding access endpoint is:
                            `GET /data/user/{itemId}`
                        
                        """
        )
        @JsonMerge
        private AccessConfig access;

        @AssertTrue
        private boolean isAllowedSchemaRef() {
            if (this.schemaRef == null) return true;
            String scheme = this.schemaRef.getScheme();
            return "http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme)
                    || "file".equalsIgnoreCase(scheme);
        }


        @AssertTrue
        private boolean isOwnerOnlyRequiresAuth() {
            if (access == null) return true;
            if (access.isOwnerOnly()) {
                if (register == null) return false;
                return register.isAuthorizationRequired();
            }
            return true;
        }
    }

    @Data
    @JsonPropertyOrder({"authorizationRequired", "passwordRequired", "rateLimit"})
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
    @JsonPropertyOrder({"ownerOnly", "rateLimit"})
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
        @Schema(
                description = "Rate limiting configuration for access requests."
        )
        private RateLimit rateLimit;
    }

    // @formatter:off
    public enum PasswordRequired { ALWAYS, NEVER, OPTIONAL }
    // @formatter:on

    @Data
    @JsonPropertyOrder({"enabled", "requests", "perSeconds"})
    public static class RateLimit {
        @Schema(
                description = "Indicates whether rate limiting is enabled for this operation.",
                defaultValue = "false"
        )
        private boolean enabled = false;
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
