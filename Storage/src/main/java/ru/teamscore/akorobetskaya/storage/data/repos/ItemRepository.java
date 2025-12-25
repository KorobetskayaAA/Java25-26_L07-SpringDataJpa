package ru.teamscore.akorobetskaya.storage.data.repos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;
import ru.teamscore.akorobetskaya.storage.data.entities.Item;

import java.util.UUID;

public interface ItemRepository
        extends JpaRepository<Item, UUID> {
    Item findByReferenceEntity_Code(@NonNull String code);
}
