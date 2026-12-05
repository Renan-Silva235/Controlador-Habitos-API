package com.habito_controle.Exceptions;

import com.habito_controle.Enums.Codes;
import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final Codes code;
    public ApiException(HttpStatus status, Codes code) {
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus(){
        return status;
    }
    public Codes getCode(){return code;}
}
