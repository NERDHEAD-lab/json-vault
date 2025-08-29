package kr.nerdlab.vault.core.controller;

import com.fasterxml.jackson.databind.JsonNode;
import kr.nerdlab.vault.core.config.ServerConfig;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ComponentController {
    private final ServerConfig.Component component;

    public ComponentController(ServerConfig.Component component) {
        this.component = component;
    }

    // TODO
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<?> listAll() {
        return ResponseEntity.ok(List.of(/* ... */));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> access(
                                    @PathVariable("id") String id) {
        return ResponseEntity.ok(Map.of("id", id));
    }

    @PostMapping(
            consumes = "application/json",
            produces = "application/json"
    )
    public ResponseEntity<?> register(@RequestBody JsonNode body) {
        return ResponseEntity.ok(
                Map.of(
                        "status", "created",
                        "id", UUID.randomUUID().toString()
                )
        );
    }
}
