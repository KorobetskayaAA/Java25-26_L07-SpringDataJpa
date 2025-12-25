package ru.teamscore.akorobetskaya.storage.model.entities;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NonNull;

import java.time.LocalDateTime;

@Data
public class Movement {
    @NonNull
    private final String number;
    @NonNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private final LocalDateTime created;
    @NonNull
    private final String sourceStorageCode;
    @NonNull
    private final String destinationStorageCode;
    private final Iterable<Item> items;

    @Data
    public static class Item {
        private final String itemCode;
        private final double quantity;
    }
}
