package ru.teamscore.akorobetskaya.storage.data.repos;

import org.springframework.data.repository.CrudRepository;
import ru.teamscore.akorobetskaya.storage.data.entities.Operation;

import java.util.UUID;

public interface OperationRepository
        extends CrudRepository<Operation, UUID> {
}