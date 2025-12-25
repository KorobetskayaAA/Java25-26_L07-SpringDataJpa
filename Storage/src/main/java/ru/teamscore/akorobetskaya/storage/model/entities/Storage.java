package ru.teamscore.akorobetskaya.storage.model.entities;

import lombok.Data;
import lombok.NonNull;

@Data
public class Storage {
    @NonNull
    private final String code;
    @NonNull
    private final String title;
    @NonNull
    private final String location;

    private final Iterable<Item> items;

    @Data
    public static class Item {
        private final String code;
        private final String title;
        private final double quantity;
    }
}
