package com.habito_controle.Exceptions;

import com.habito_controle.Enums.Codes;
import org.springframework.http.HttpStatus;

public class TooManyAttemptsException extends ApiException {
    public TooManyAttemptsException(Codes code) {
        super(HttpStatus.TOO_MANY_REQUESTS, code);
    }
}
