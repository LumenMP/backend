package dev.lumenmp.backend.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
public final class APIException extends RuntimeException {

    private final ErrorCode code;

    public APIException(final ErrorCode code) {
        super(code.getMessage());
        this.code = code;
    }

    @Getter
    @RequiredArgsConstructor
    public enum ErrorCode {
        INVALID_PROFILE_ID(HttpStatus.BAD_REQUEST, "Invalid profile id"),
        INVALID_PROFILE_NAME(HttpStatus.BAD_REQUEST, "Invalid profile name"),
        INVALID_DISCORD_ID(HttpStatus.BAD_REQUEST, "Invalid Discord id"),
        PROFILE_ID_ALREADY_USED(HttpStatus.CONFLICT, "Profile id is already used"),
        PROFILE_NAME_ALREADY_USED(HttpStatus.CONFLICT, "Profile name is already used"),
        DISCORD_ID_ALREADY_USED(HttpStatus.CONFLICT, "Discord id is already used"),
        DISCORD_LINK_CODE_NOT_FOUND(HttpStatus.NOT_FOUND, "Discord link code is unknown or expired"),
        PROFILE_NOT_FOUND(HttpStatus.NOT_FOUND, "Profile not found"),
        INVALID_LANGUAGE_ID(HttpStatus.BAD_REQUEST, "Invalid language id"),
        INVALID_LANGUAGE_HEAD_TEXTURE(HttpStatus.BAD_REQUEST, "Invalid language head texture"),
        LANGUAGE_ID_ALREADY_USED(HttpStatus.CONFLICT, "Language id is already used"),
        UNKNOWN_LANGUAGE(HttpStatus.BAD_REQUEST, "Unknown language"),
        INVALID_RANK_TYPE_ID(HttpStatus.BAD_REQUEST, "Invalid rank type id"),
        RANK_TYPE_ID_ALREADY_USED(HttpStatus.CONFLICT, "Rank type id is already used"),
        RANK_TYPE_NOT_FOUND(HttpStatus.NOT_FOUND, "Rank type not found"),
        RANK_TYPE_NOT_DELETABLE(HttpStatus.CONFLICT, "Rank type cannot be deleted"),
        INVALID_RANK_DURATION(HttpStatus.BAD_REQUEST, "Invalid rank duration"),
        RANK_NOT_FOUND(HttpStatus.NOT_FOUND, "Rank not found"),
        INVALID_SERVER_NAME(HttpStatus.BAD_REQUEST, "Invalid server name"),
        INVALID_SERVER_TYPE(HttpStatus.BAD_REQUEST, "Invalid server type"),
        INVALID_SERVER_HOST(HttpStatus.BAD_REQUEST, "Invalid server host"),
        INVALID_SERVER_PORT(HttpStatus.BAD_REQUEST, "Invalid server port"),
        ;

        private final HttpStatus status;
        private final String message;
    }
}
