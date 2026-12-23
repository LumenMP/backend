package dev.lumenmp.backend.profile;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Document(collection = "profiles")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Profile {

    @Id
    private UUID id;

    @Indexed(unique = true, collation = "{ 'locale': 'en', 'strength': 2 }")
    private String name;

    private int hostingTickets = 0;
    private int coins = 0;

    private Locale locale = Locale.of("fr");

    private Instant createdAt = Instant.now();

    public Profile(final UUID id, final String name) {
        this.id = id;
        this.name = name;
    }
}
