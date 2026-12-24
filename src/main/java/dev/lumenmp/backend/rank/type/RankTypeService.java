package dev.lumenmp.backend.rank.type;

import dev.lumenmp.backend.event.EventPublisher;
import dev.lumenmp.backend.event.EventType;
import dev.lumenmp.backend.exception.APIException;
import dev.lumenmp.backend.rank.RankRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RankTypeService {

    public static final String DEFAULT_ID = "default";

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_-]{1,32}");

    private final RankTypeRepository rankTypeRepository;
    private final RankRepository rankRepository;
    private final EventPublisher eventPublisher;

    public Mono<RankType> createRankType(final RankType rankType) {
        validate(rankType);
        return this.rankTypeRepository
                .insert(rankType)
                .onErrorMap(
                        DuplicateKeyException.class,
                        _ -> new APIException(APIException.ErrorCode.RANK_TYPE_ID_ALREADY_USED));
    }

    public Mono<RankType> saveRankType(final RankType rankType) {
        validate(rankType);
        return this.requireRankType(rankType.getId())
                .flatMap(_ -> this.rankTypeRepository.save(rankType))
                .flatMap(saved -> this.eventPublisher
                        .publish(EventType.RANK_TYPE_CHANGED, saved.getId())
                        .thenReturn(saved));
    }

    public Mono<Void> deleteRankType(final String id) {
        if (DEFAULT_ID.equals(id)) {
            throw new APIException(APIException.ErrorCode.RANK_TYPE_NOT_DELETABLE);
        }

        return this.requireRankType(id)
                .flatMap(_ -> this.rankRepository
                        .deleteByRankType(id)
                        .then(this.rankTypeRepository.deleteById(id))
                        .then(this.eventPublisher.publish(EventType.RANK_TYPE_DELETED, id)));
    }

    public Mono<RankType> findRankTypeById(final String id) {
        return this.rankTypeRepository.findById(id);
    }

    public Flux<RankType> findRankTypes() {
        return this.rankTypeRepository.findAll(Sort.by(Sort.Direction.DESC, "weight"));
    }

    public Mono<RankType> requireRankType(final String id) {
        return this.rankTypeRepository
                .findById(id)
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.RANK_TYPE_NOT_FOUND)));
    }

    private static void validate(final RankType rankType) {
        if (rankType.getId() == null || !ID_PATTERN.matcher(rankType.getId()).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_RANK_TYPE_ID);
        }
    }
}
