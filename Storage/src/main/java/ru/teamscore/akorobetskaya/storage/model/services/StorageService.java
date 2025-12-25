package ru.teamscore.akorobetskaya.storage.model.services;

import lombok.AllArgsConstructor;
import lombok.NonNull;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.teamscore.akorobetskaya.storage.data.entities.*;
import ru.teamscore.akorobetskaya.storage.data.entities.embeddable.*;
import ru.teamscore.akorobetskaya.storage.data.repos.*;
import ru.teamscore.akorobetskaya.storage.model.entities.*;
import ru.teamscore.akorobetskaya.storage.model.entities.Storage;
import ru.teamscore.akorobetskaya.storage.model.exceptions.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;

@Service
@AllArgsConstructor
public class StorageService {
    private final OperationDocumentRepository operationDocumentRepository;
    private final StoredItemRepository storedItemRepository;
    private final StorageRepository storageRepository;
    private final ItemRepository itemRepository;
    private final OperationRepository operationRepository;
    private final ModelMapper modelMapper;

    public Storage getAllStoredItems(String storageCode) {
        var storageDb = getStorage(storageCode);
        //return modelMapper.map(storageDb, Storage.class);
        return new Storage(
                storageDb.getReferenceEntity().getCode(),
                storageDb.getTitle(),
                storageDb.getLocation(),
                storageDb.getStoredItems().stream()
                        .map(si -> new Storage.Item(
                                si.getItem().getReferenceEntity().getCode(),
                                si.getItem().getTitle(),
                                si.getQuantity()
                        ))
                        .toList()
        );
    }

    @Transactional
    public Residual processIncome(Income income) {
        var destination = getStorage(income.getDestinationStorageCode());
        OperationDocument document = createDocument(
                income.getNumber(),
                income.getCreated(),
                null,
                destination
        );
        var residualItems = new HashSet<Residual.Item>();
        for (var opItem : income.getItems()) {
            Item item = getItem(opItem.getItemCode());
            double increasedQuantity = putItem(item, destination, opItem.getQuantity());
            document.getOperations().add(saveOperation(document, item, opItem.getQuantity()));
            residualItems.add(new Residual.Item(
                    opItem.getItemCode(),
                    item.getTitle(),
                    increasedQuantity)
            );
        }
        return new Residual(residualItems);
    }

    @Transactional
    public Residual processSale(Sale sale) {
        var source = getStorage(sale.getSourceStorageCode());
        OperationDocument document = createDocument(
                sale.getNumber(),
                sale.getCreated(),
                source,
                null);
        var residualItems = new HashSet<Residual.Item>();
        for (var opItem : sale.getItems()) {
            Item item = getItem(opItem.getItemCode());
            double leftQuantity = takeItem(item, source, opItem.getQuantity());
            document.getOperations().add(saveOperation(document, item, opItem.getQuantity()));
            residualItems.add(new Residual.Item(
                    opItem.getItemCode(),
                    item.getTitle(),
                    leftQuantity)
            );
        }
        return new Residual(residualItems);
    }

    @Transactional
    public Residual processMovement(Movement movement) {
        var source = getStorage(movement.getSourceStorageCode());
        var destination = getStorage(movement.getDestinationStorageCode());
        OperationDocument document = createDocument(movement.getNumber(), movement.getCreated(), source, destination);
        var residualItems = new HashSet<Residual.Item>();
        for (var opItem : movement.getItems()) {
            String itemCode = opItem.getItemCode();
            Item item = getItem(itemCode);
            double leftQuantity = takeItem(item, source, opItem.getQuantity());
            double increasedQuantity = putItem(item, destination, opItem.getQuantity());
            document.getOperations().add(saveOperation(
                    document,
                    item,
                    opItem.getQuantity()
            ));
            residualItems.add(new Residual.Item(
                    itemCode,
                    item.getTitle(),
                    leftQuantity)
            );
        }
        return new Residual(residualItems);
    }


    protected ru.teamscore.akorobetskaya.storage.data.entities.Storage getStorage(String code) {
        var storageDb = storageRepository.findByReferenceEntity_Code(code);
        if (storageDb == null) {
            throw new NotFoundException(code, "source");
        }
        return storageDb;
    }

    protected Item getItem(String code) {
        Item item = itemRepository.findByReferenceEntity_Code(code);
        if (item == null) {
            throw new NotFoundException(code, "item");
        }
        return item;
    }

    protected double takeItem(Item item,
                              @NonNull
                              ru.teamscore.akorobetskaya.storage.data.entities.Storage source,
                              double quantity) {
        if (!storedItemRepository
                .existsSufficientQuantityItemAtStorage(item, source, quantity)) {
            throw new NotEnoughStoredQuantityException(item, source, quantity);
        }
        storedItemRepository
                .updateDecreaseQuantityByItemAndStorage(quantity, item, source);
        return storedItemRepository.findByItemAndStorage(item, source)
                .orElseGet(() -> new StoredItem())
                .getQuantity();
    }

    protected double putItem(Item item,
                             @NonNull
                             ru.teamscore.akorobetskaya.storage.data.entities.Storage destination,
                             double quantity) {
        var storedItem = storedItemRepository.findByItemAndStorage(item, destination)
                .orElseGet(() -> new StoredItem(item, destination, 0));
        storedItem.addQuantity(quantity);
        storedItemRepository.save(storedItem);
        return storedItem.getQuantity();
    }

    protected OperationDocument createDocument(String number,
                                               LocalDateTime date,
                                               ru.teamscore.akorobetskaya.storage.data.entities.Storage source,
                                               ru.teamscore.akorobetskaya.storage.data.entities.Storage destination) {
        if (operationDocumentRepository.existsByDocumentEntity_Number(number)) {
            throw new DocumentAlreadyExistsException(number);
        }
        OperationDocument document = new OperationDocument();
        document.getDocumentEntity().setNumber(number);
        document.getDocumentEntity().setDocumentDate(date);
        document.setSource(source);
        document.setDestination(destination);
        return operationDocumentRepository.save(document);
    }

    protected Operation saveOperation(OperationDocument document,
                                      Item item,
                                      double quantity) {
        Operation operation = new Operation();
        operation.setOperationDocument(document);
        operation.setItem(item);
        operation.setQuantity(quantity);
        return operationRepository.save(operation);
    }
}
