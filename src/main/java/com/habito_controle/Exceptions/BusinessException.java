package com.habito_controle.Exceptions;

import com.habito_controle.Enums.Codes;
import org.springframework.http.HttpStatus;

public class BusinessException extends ApiException {
    public BusinessException(Codes code) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, code);
    }
}
