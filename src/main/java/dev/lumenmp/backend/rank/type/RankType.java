package dev.lumenmp.backend.rank.type;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "rank_types")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RankType {

    @Id
    private String id;
    private String name;
    private String display;

    private int weight;

    private boolean unlimitedHostingTickets;
    private boolean visible;
    private boolean staff;
}
