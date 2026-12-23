package dev.lumenmp.backend.rank;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "ranks")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Rank {

    @Id
    private UUID id;
    private UUID source;

    @Indexed
    private UUID owner;

    private String rankType;

    private Duration duration;

    private Instant grantedAt;

    public boolean expired(final Instant now) {
        return this.duration != null && !now.isBefore(this.grantedAt.plus(this.duration));
    }
}
