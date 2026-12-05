package com.habito_controle.Exceptions;

import com.habito_controle.Enums.Codes;
import org.springframework.http.HttpStatus;

public class UnauthorizedException extends ApiException {
   public UnauthorizedException(Codes code) {
        super(HttpStatus.UNAUTHORIZED, code);
    }
}
