package kr.nerdlab.vault.core.config;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.net.URI;
import java.util.List;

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

    // @formatter:off
    public Defaults getDefaults() { return defaults; }
    public void setDefaults(Defaults defaults) { this.defaults = defaults; }

    public List<Component> getComponents() { return components; }
    public void setComponents(List<Component> components) { this.components = components; }
    // @formatter:on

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

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Defaults {
        @Valid
        private RegisterConfig register;
        @Valid
        private AccessConfig access;

        // @formatter:off
        public RegisterConfig getRegister() { return register; }
        public void setRegister(RegisterConfig register) { this.register = register; }

        public AccessConfig getAccess() { return access; }
        public void setAccess(AccessConfig access) { this.access = access; }
        // @formatter:off
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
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
                format = "uri"
        )
        @NotBlank
        @Pattern(regexp = "^(https?|file)://.*")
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

        // @formatter:off
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public URI getSchemaRef() { return schemaRef; }
        public void setSchemaRef(URI schemaRef) { this.schemaRef = schemaRef; }

        public RegisterConfig getRegister() { return register; }
        public void setRegister(RegisterConfig register) { this.register = register; }
//
        public AccessConfig getAccess() { return access; }
        public void setAccess(AccessConfig access) { this.access = access; }
        // @formatter:on

        @AssertTrue
        private boolean isAllowedSchemaRef() {
            if (this.schemaRef == null) return true;
            String scheme = this.schemaRef.getScheme();
            return "http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme)
                    || "file".equalsIgnoreCase(scheme);
        }

    }

    public static class RegisterConfig {
        @Schema(defaultValue = "false")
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
        private RateLimit rateLimit;

        // @formatter:off
        public boolean isAuthorizationRequired() { return authorizationRequired; }
        public void setAuthorizationRequired(boolean authorizationRequired) { this.authorizationRequired = authorizationRequired; }

        public PasswordRequired getPasswordRequired() { return passwordRequired; }
        public void setPasswordRequired(PasswordRequired passwordRequired) { this.passwordRequired = passwordRequired; }

        public RateLimit getRateLimit() { return rateLimit; }
        public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }
        // @formatter:on
    }

    public static class AccessConfig {
        @Schema(
                description = "If true, only the owner of the data can access it. If false, any authenticated user can access the data. only applies when $.register.authorizationRequired is true.",
                defaultValue = "true"
        )
        private boolean ownerOnly = true;
        @Valid
        private RateLimit rateLimit;

        // @formatter:off
        public boolean isOwnerOnly() { return ownerOnly; }
        public void setOwnerOnly(boolean ownerOnly) { this.ownerOnly = ownerOnly; }

        public RateLimit getRateLimit() { return rateLimit; }
        public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }
        // @formatter:on
    }

    // @formatter:off
    public enum PasswordRequired { ALWAYS, NEVER, OPTIONAL }
    // @formatter:on

    public static class RateLimit {
        private boolean enabled = false;
        private int requests = 10;
        private int perSeconds = 60;

        // @formatter:off
        public int getRequests() { return requests; }
        public void setRequests(int requests) { this.requests = requests; }

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public int getPerSeconds() { return perSeconds; }
        public void setPerSeconds(int perSeconds) { this.perSeconds = perSeconds; }
        // @formatter:on
    }

}
