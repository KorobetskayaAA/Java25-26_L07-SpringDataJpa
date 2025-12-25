package ru.teamscore.akorobetskaya.storage.model.entities;

import lombok.Data;

@Data
public class Residual {
    private final Iterable<Item> items;

    @Data
    public static class Item {
        private final String code;
        private final String title;
        private final double quantity;
    }
}
