package kr.nerdlab.vault.core.config;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
//@JsonIgnoreProperties(value = {"$schema"})
public class ServerConfig {
    private Defaults defaults = new Defaults();
    private List<Component> components = new ArrayList<>();

    public Defaults getDefaults() {
        return defaults;
    }

    public void setDefaults(Defaults defaults) {
        this.defaults = defaults;
    }

    public List<Component> getComponents() {
        return components;
    }

    public void setComponents(List<Component> components) {
        this.components = components;
    }

    // ---- inner types ----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Defaults {
        // @formatter:off
//        private RegisterConfig register;
//        private AccessConfig access;

//        public RegisterConfig getRegister() { return register; }
//        public void setRegister(RegisterConfig register) { this.register = register; }

//        public AccessConfig getAccess() { return access; }
//        public void setAccess(AccessConfig access) { this.access = access; }
        // @formatter:off
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Component {
        // @formatter:off
        @NotBlank private String id;
        private String description;
        @NotBlank private String path;
        @NotBlank private String schemaRef;

//        private RegisterConfig register;
//        private AccessConfig access;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getSchemaRef() { return schemaRef; }
        public void setSchemaRef(String schemaRef) { this.schemaRef = schemaRef; }

//        public RegisterConfig getRegister() { return register; }
//        public void setRegister(RegisterConfig register) { this.register = register; }

//        public AccessConfig getAccess() { return access; }
//        public void setAccess(AccessConfig access) { this.access = access; }
        // @formatter:on
    }
}
