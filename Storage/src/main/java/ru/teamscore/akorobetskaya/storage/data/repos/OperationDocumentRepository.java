package ru.teamscore.akorobetskaya.storage.data.repos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;
import ru.teamscore.akorobetskaya.storage.data.entities.OperationDocument;

import java.util.UUID;

public interface OperationDocumentRepository
        extends JpaRepository<OperationDocument, UUID> {
    boolean existsByDocumentEntity_Number(@NonNull String number);
}
