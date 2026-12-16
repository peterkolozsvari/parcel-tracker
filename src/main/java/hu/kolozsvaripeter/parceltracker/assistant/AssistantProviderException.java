package hu.kolozsvaripeter.parceltracker.assistant;

import java.io.IOException;

/** Safe diagnostics only: never retain provider bodies, prompts, keys or parser exceptions. */
final class AssistantProviderException extends IOException {
    enum Failure { HTTP_ERROR, EMPTY_RESPONSE, RESPONSE_TOO_LARGE, TOKEN_LIMIT, BLOCKED_RESPONSE, INCOMPLETE_RESPONSE, INVALID_RESPONSE }

    private final Failure failure;
    private final int httpStatus;

    AssistantProviderException(Failure failure, int httpStatus) {
        super(failure.name());
        this.failure = failure;
        this.httpStatus = httpStatus;
    }

    Failure failure() { return failure; }
    int httpStatus() { return httpStatus; }
}
