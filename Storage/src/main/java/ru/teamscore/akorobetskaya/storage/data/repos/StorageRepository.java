package ru.teamscore.akorobetskaya.storage.data.repos;

import org.springframework.data.repository.CrudRepository;
import org.springframework.lang.NonNull;
import ru.teamscore.akorobetskaya.storage.data.entities.Storage;

import java.util.UUID;

public interface StorageRepository extends CrudRepository<Storage, UUID> {
    Storage findByReferenceEntity_Code(@NonNull String code);
}
