package dev.lumenmp.backend.language;

import dev.lumenmp.backend.exception.APIException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class LanguageService {

    private static final String UNDETERMINED_ID = "und";
    private static final Pattern HEAD_TEXTURE_PATTERN = Pattern.compile("[0-9a-f]{1,64}");

    private final LanguageRepository languageRepository;

    private static void validate(final Language language) {
        if (!isCanonicalLanguageTag(language.getId())) {
            throw new APIException(APIException.ErrorCode.INVALID_LANGUAGE_ID);
        }

        if (language.getHeadTexture() == null
                || !HEAD_TEXTURE_PATTERN.matcher(language.getHeadTexture()).matches()) {
            throw new APIException(APIException.ErrorCode.INVALID_LANGUAGE_HEAD_TEXTURE);
        }
    }

    private static boolean isCanonicalLanguageTag(final String id) {
        return id != null
                && !UNDETERMINED_ID.equals(id)
                && Locale.forLanguageTag(id).toLanguageTag().equals(id);
    }

    public Mono<Language> createLanguage(final Language language) {
        validate(language);
        return this.languageRepository
                .insert(language)
                .onErrorMap(
                        DuplicateKeyException.class,
                        _ -> new APIException(APIException.ErrorCode.LANGUAGE_ID_ALREADY_USED));
    }

    public Flux<Language> findLanguages() {
        return this.languageRepository.findAll(Sort.by("id"));
    }

    public Mono<Language> requireLanguage(final String id) {
        return Mono.justOrEmpty(id)
                .flatMap(this.languageRepository::findById)
                .switchIfEmpty(Mono.error(() -> new APIException(APIException.ErrorCode.UNKNOWN_LANGUAGE)));
    }
}
