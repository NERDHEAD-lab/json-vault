package kr.nerdlab.vault.core.schema.dialect;

import com.github.victools.jsonschema.generator.SchemaVersion;
import com.networknt.schema.SpecVersion;

public enum JsonSchemaDialect {
    DRAFT_2020_12(SchemaVersion.DRAFT_2020_12, SpecVersion.VersionFlag.V202012),
    DRAFT_2019_09(SchemaVersion.DRAFT_2019_09, SpecVersion.VersionFlag.V201909),
    DRAFT_7      (SchemaVersion.DRAFT_7,       SpecVersion.VersionFlag.V7),
    DRAFT_6      (SchemaVersion.DRAFT_6,       SpecVersion.VersionFlag.V6),
    ;

    private final SchemaVersion victools;
    private final SpecVersion.VersionFlag networknt;

    JsonSchemaDialect(SchemaVersion v, SpecVersion.VersionFlag n) {
        this.victools = v; this.networknt = n;
    }

    public SchemaVersion victools() { return victools; }
    public SpecVersion.VersionFlag networknt() { return networknt; }
}
