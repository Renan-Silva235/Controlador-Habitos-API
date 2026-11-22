package com.habito_controle.GenericDto;

import com.habito_controle.Enums.Codes;

public record ApiResponse<T>(
        boolean success,
        Codes code,
        T data
) {
    public static <T> ApiResponse<T> success(Codes code){
        return new ApiResponse<>(true, code, null);
    }

    public static <T> ApiResponse<T> success(Codes code, T data){
        return new ApiResponse<>(true, code, data);
    }
}
