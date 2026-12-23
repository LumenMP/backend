package dev.lumenmp.backend.security;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Set;

@Document(collection = "api_keys")
public record ApiKey(@Id String id, String service, Set<Scope> scopes, boolean revoked, Instant createdAt) {

    public ApiKey revoke() {
        return new ApiKey(this.id, this.service, this.scopes, true, this.createdAt);
    }
}
