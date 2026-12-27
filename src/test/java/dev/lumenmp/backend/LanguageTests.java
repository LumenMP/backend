package dev.lumenmp.backend;

import dev.lumenmp.backend.language.LanguageRepository;
import dev.lumenmp.backend.profile.ProfileService;
import dev.lumenmp.backend.security.Scope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LanguageTests extends ApiTests {

    private static final String HEAD_TEXTURE = "4cac9774da1217248532ce147f7831f67a12fdcca1cf0cb4b3848de6bc94b4";

    @Autowired
    private LanguageRepository languageRepository;

    @Autowired
    private ProfileService profileService;

    private static String languageJson(final String id, final String headTexture) {
        return "{\"id\":\"%s\",\"headTexture\":\"%s\"}".formatted(id, headTexture);
    }

    @Test
    void createsSelectableLanguages() throws Exception {
        this.key = this.key(Scope.LANGUAGES_WRITE, Scope.PROFILES_READ, Scope.PROFILES_WRITE);
        final String language = languageJson("pt-BR", HEAD_TEXTURE);
        final UUID id = UUID.randomUUID();
        this.profileService.createProfile(id, "l" + id.toString().substring(0, 8)).block();
        try {
            assertEquals(language, this.ok(this.send("POST", "/api/languages", language)));
            this.fails(409, "LANGUAGE_ID_ALREADY_USED", this.send("POST", "/api/languages", language));

            final String languages = this.ok(this.send("GET", "/api/languages", null));
            assertTrue(languages.contains(language), languages);

            this.ok(this.send("PUT", "/api/profiles/" + id + "/locale", "{\"locale\":\"pt-BR\"}"));
            assertEquals(
                    Locale.of("pt", "BR"),
                    this.profileService.findProfileById(id).block().getLocale());
        } finally {
            this.languageRepository.deleteById("pt-BR").block();
        }
    }

    @Test
    void rejectsInvalidLanguages() throws Exception {
        this.key = this.key(Scope.LANGUAGES_WRITE);
        for (final String id : new String[] {"", "und", "ES", "pt_BR", "pt-br", "not a tag"}) {
            this.fails(400, "INVALID_LANGUAGE_ID",
                    this.send("POST", "/api/languages", languageJson(id, HEAD_TEXTURE)));
        }
        this.fails(400, "INVALID_LANGUAGE_ID", this.send("POST", "/api/languages", "{}"));

        for (final String headTexture : new String[] {"", "xyz", "a".repeat(65)}) {
            this.fails(400, "INVALID_LANGUAGE_HEAD_TEXTURE",
                    this.send("POST", "/api/languages", languageJson("es", headTexture)));
        }
        this.fails(400, "INVALID_LANGUAGE_HEAD_TEXTURE", this.send("POST", "/api/languages", "{\"id\":\"es\"}"));
    }

    @Test
    void requiresTheWriteScopeToCreate() throws Exception {
        final String key = this.key(Scope.PROFILES_READ, Scope.PROFILES_WRITE);
        assertEquals(
                403, this.send("POST", "/api/languages", key, languageJson("es", HEAD_TEXTURE)).statusCode());
    }

    @Test
    void listsBuiltinLanguages() throws Exception {
        this.key = this.key(Scope.PROFILES_READ);
        assertEquals(
                "[{\"id\":\"en\",\"headTexture\":\"4cac9774da1217248532ce147f7831f67a12fdcca1cf0cb4b3848de6bc94b4\"},"
                        + "{\"id\":\"fr\",\"headTexture\":\"51269a067ee37e63635ca1e723b676f139dc2dbddff96bbfef99d8b35c996bc\"}]",
                this.ok(this.send("GET", "/api/languages", null)));
    }

    @Test
    void requiresTheReadScope() throws Exception {
        assertEquals(401, this.send("GET", "/api/languages", null, null).statusCode());
        assertEquals(403, this.send("GET", "/api/languages", this.key(Scope.RANKS_READ), null).statusCode());
    }
}
