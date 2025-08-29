package kr.nerdlab.vault.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(
        scanBasePackages = {
                "kr.nerdlab.vault.core.controller",
                "kr.nerdlab.vault.core.config",
        }
)
public class JsonVaultApplication {
    public static void main(String[] args) {
        SpringApplication.run(JsonVaultApplication.class, args);
    }
}
