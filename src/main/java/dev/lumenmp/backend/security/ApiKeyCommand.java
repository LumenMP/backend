package dev.lumenmp.backend.security;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ApiKeyCommand implements ApplicationRunner {

    private static final String CREATE_OPTION = "create-api-key";
    private static final String REVOKE_OPTION = "revoke-api-key";
    private static final String SCOPES_OPTION = "scopes";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final ApiKeyService apiKeyService;
    private final ApplicationContext context;

    public static boolean isRequested(final ApplicationArguments args) {
        return args.containsOption(CREATE_OPTION) || args.containsOption(REVOKE_OPTION);
    }

    private static String option(final ApplicationArguments args, final String name) {
        final List<String> values = args.getOptionValues(name);
        if (values == null || values.size() != 1 || values.getFirst().isBlank()) {
            throw new IllegalArgumentException("Expected exactly one value: --" + name + "=<value>");
        }
        return values.getFirst();
    }

    @Override
    public void run(final ApplicationArguments args) {
        if (args.containsOption(CREATE_OPTION)) {
            this.create(option(args, CREATE_OPTION), option(args, SCOPES_OPTION));
        } else if (args.containsOption(REVOKE_OPTION)) {
            this.revoke(option(args, REVOKE_OPTION));
        } else {
            return;
        }

        System.exit(SpringApplication.exit(this.context));
    }

    private void create(final String service, final String scopeList) {
        final Set<Scope> scopes =
                Arrays.stream(scopeList.split(",")).map(Scope::fromValue).collect(Collectors.toSet());
        final var created = this.apiKeyService.createKey(service, scopes).block(TIMEOUT);
        System.out.printf(
                "API key for %s (shown only once): %s%nId, for revocation: %s%n", service, created.key(), created.id());
    }

    private void revoke(final String id) {
        final ApiKey revoked = this.apiKeyService.revokeKey(id).block(TIMEOUT);
        if (revoked == null) {
            throw new IllegalArgumentException("No API key with id " + id);
        }
        System.out.printf("Revoked API key %s of %s%n", id, revoked.service());
    }
}
