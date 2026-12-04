package com.habito_controle.Exceptions;

import com.habito_controle.Enums.Codes;

public class EmailAlreadyExistsException extends RuntimeException {
    private final Codes code;

    public EmailAlreadyExistsException(Codes code){
        this.code = code;
    }
    public Codes getCode(){
        return code;
    }
}
