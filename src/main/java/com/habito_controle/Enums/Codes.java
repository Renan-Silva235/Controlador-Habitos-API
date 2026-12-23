package com.habito_controle.Enums;

public enum Codes {

    // códigos dos campos de cadatro
    INVALID_ARGUMENTS_NAME,
    INVALID_ARGUMENTS_EMAIL,
    INVALID_ARGUMENTS_EMAILALREADYEXIST,
    INVALID_ARGUMENTS_PASSWORD,
    REGISTER_SUCCESS,

    //códigos de verificação de email
    INVALID_CODE,
    VALID_CODE,
    EXPIRED_CODE,
    TOO_MANY_ATTEMPTS,

    //códigos de erros de campos obrigatórios
    NAME_REQUIRED,
    EMAIL_REQUIRED,
    PASSWORD_REQUIRED,

    UNAUTHORIZED_LOGIN,
    EMAIL_NOT_VERIFIED,
    SESSION_EXPIRED,

    //códigos de hábito
    HABIT_NOT_FOUND,

    //códigos de registro diário
    DAILY_LOG_NOT_FOUND,
    DAILY_LOG_ALREADY_EXISTS,
    DAILY_LOG_FUTURE_DATE,
    DAILY_LOG_BEFORE_HABIT_CREATION,
    HABIT_ARCHIVED,

    //códigos de estatísticas
    STATISTICS_MONTH_OUT_OF_RANGE,

    //erros internos
    INTERNAL_ERROR_EMAIL

}