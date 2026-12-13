package com.habito_controle.Habit.enums;

import org.springframework.data.domain.Sort;

public enum HabitSortOrder {
    RECENT(Sort.by(Sort.Direction.DESC, "createdAt")),
    OLDEST(Sort.by(Sort.Direction.ASC, "createdAt")),
    AZ(Sort.by(Sort.Order.asc("name").ignoreCase())),
    ZA(Sort.by(Sort.Order.desc("name").ignoreCase()));

    private final Sort sort;

    HabitSortOrder(Sort sort) {
        this.sort = sort;
    }

    public Sort getSort() {
        return sort;
    }

    public static HabitSortOrder fromParam(String param) {
        if (param == null) {
            return RECENT;
        }
        return switch (param.toLowerCase()) {
            case "antigos" -> OLDEST;
            case "az" -> AZ;
            case "za" -> ZA;
            default -> RECENT;
        };
    }
}