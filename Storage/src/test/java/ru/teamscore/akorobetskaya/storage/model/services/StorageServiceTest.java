package ru.teamscore.akorobetskaya.storage.model.services;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.teamscore.akorobetskaya.storage.data.entities.*;
import ru.teamscore.akorobetskaya.storage.data.entities.Storage;
import ru.teamscore.akorobetskaya.storage.data.repos.*;
import ru.teamscore.akorobetskaya.storage.model.entities.*;
import ru.teamscore.akorobetskaya.storage.model.exceptions.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class StorageServiceTest {

    @MockitoBean
    OperationDocumentRepository operationDocumentRepository;
    @MockitoBean
    StoredItemRepository storedItemRepository;
    @MockitoBean
    StorageRepository storageRepository;
    @MockitoBean
    ItemRepository itemRepository;
    @MockitoBean
    OperationRepository operationRepository;

    @Autowired
    StorageService service;

    // Для всех тестов используем одинаковый набор items и storage
    HashMap<String, Item> mockItems = new HashMap<>();
    static final String mockStorageCode = "T001";
    Storage mockStorage;
    static final double mockStoredQuantity = 100.0;

    // mock repositories for items and storage
    @BeforeEach
    void mockItemsStorage() {
        mockItems.put("ААА000111", new Item("ААА000111", "Шерсть"));
        mockItems.put("ААА000112", new Item("ААА000112", "Брюки"));
        mockItems.put("БВГ000113", new Item("БВГ000113", "Ванна"));
        mockItems.put("LAA000113", new Item("LAA000113", "Бампер"));
        mockStorage = new Storage(mockStorageCode, "Test storage", "Test location");
        for (var item : mockItems.values()) {
            StoredItem storedItem = new StoredItem(item, mockStorage, mockStoredQuantity);
            mockStorage.getStoredItems().add(storedItem);
        }
        for (var item : mockItems.values()) {
            when(itemRepository.findByReferenceEntity_Code(item.getCode()))
                    .thenReturn(item);
        }
        for (var storedItem : mockStorage.getStoredItems()) {
            when(storedItemRepository.findByItemAndStorage(storedItem.getItem(), mockStorage))
                    .thenReturn(Optional.of(storedItem));
        }
        when(storageRepository.findByReferenceEntity_Code(mockStorageCode))
                .thenReturn(mockStorage);
    }

    /* Необязательно - проверяем, что сервис успешно создан */
    @Test
    void contextLoads() {
        assertNotNull(service);
    }

    @Test
    void getAllStoredItems_correctlyMapped() {
        // Arrange: in BeforeAll and BeforeEach

        // Act: call the method
        ru.teamscore.akorobetskaya.storage.model.entities.Storage resultStorage =
                service.getAllStoredItems(mockStorageCode);

        // Assert:
        // check if returned storage is correct
        assertNotNull(resultStorage);
        assertEquals(mockStorageCode, resultStorage.getCode());
        assertEquals(mockStorage.getTitle(), resultStorage.getTitle());
        assertEquals(mockStorage.getLocation(), resultStorage.getLocation());
        // check that all items present with correct quantities
        assertEquals(mockItems.size(), getIterableCount(resultStorage.getItems()));
        resultStorage.getItems().forEach(
                i -> {
                    var mockStoredItem = mockStorage.getStoredItems().stream()
                            .filter(si -> si.getItem().getCode() == i.getCode())
                            .findFirst();
                    assertTrue(mockStoredItem.isPresent());
                    assertEquals(mockStoredItem.get().getQuantity(), i.getQuantity());
                }
        );
        // verify repository interaction
        verify(storageRepository, times(1))
                .findByReferenceEntity_Code(mockStorageCode);
    }

    @Test
    void processIncome_correctlySaved() {
        // Arrange
        // facts
        String documentNumber = "TEST_I001";
        LocalDateTime documentCreated = LocalDateTime.now();
        HashMap<Item, Double> itemsToIncome = new HashMap<>();
        itemsToIncome.put(mockItems.get("ААА000111"), 1.0);
        itemsToIncome.put(mockItems.get("БВГ000113"), 100.0);
        // create income
        Income income = new Income(
                documentNumber,
                documentCreated,
                mockStorage.getReferenceEntity().getCode(),
                itemsToIncome.entrySet().stream()
                        .map(e ->
                            new Income.Item(e.getKey().getCode(), e.getValue())
                        ).toList()
        );
        // mock document
        when(operationDocumentRepository.existsByDocumentEntity_Number(documentNumber))
                .thenReturn(false);
        OperationDocument mockDocument = new OperationDocument();
        mockDocument.setDestination(mockStorage);
        mockDocument.getDocumentEntity().setNumber(documentNumber);
        mockDocument.getDocumentEntity().setDocumentDate(documentCreated);
        for (var item : itemsToIncome.keySet()) {
            mockDocument.getOperations().add(
                    new Operation(null, item, mockDocument, itemsToIncome.get(item))
            );
        }
        // return mock document from repo when save
        when(operationDocumentRepository.save(any(OperationDocument.class)))
                .thenReturn(mockDocument);

        // Act: call service method
        Residual resultResidual =
                service.processIncome(income);

        // Assert: check if returned Residual is correct
        assertResidual(resultResidual, itemsToIncome, q -> mockStoredQuantity + q);
        // verify repository interaction
        // once get storage
        verify(storageRepository, times(1))
                .findByReferenceEntity_Code(mockStorageCode);
        // once check document
        verify(operationDocumentRepository, times(1))
                .existsByDocumentEntity_Number(documentNumber);
        // once save document
        verify(operationDocumentRepository, times(1))
                .save(any(OperationDocument.class));
        // save each operation
        verify(operationRepository, times(itemsToIncome.size()))
                .save(any(Operation.class));
        // get each stored item
        verify(storedItemRepository, times(itemsToIncome.size()))
                .findByItemAndStorage(any(Item.class), eq(mockStorage));
    }

    @Test
    void processIncome_throwsNotFoundStorage() {
        // Arrange
        // facts
        String nonExistingStorageCode = "WRONG001";
        // create empty income
        Income income = new Income("_", LocalDateTime.now(), nonExistingStorageCode, null);
        // mock storage
        when(storageRepository.findByReferenceEntity_Code(nonExistingStorageCode))
                .thenReturn(null);

        // Act + Assert: check if throws
        assertThrows(NotFoundException.class, () -> service.processIncome(income));
        // verify repository interaction
        // once get storage
        verify(storageRepository, times(1))
                .findByReferenceEntity_Code(nonExistingStorageCode);
        // never check document
        verify(operationDocumentRepository, never())
                .existsByDocumentEntity_Number(any(String.class));
        // never save document
        verify(operationDocumentRepository, never())
                .save(any(OperationDocument.class));
        // never save operations
        verify(operationRepository, never())
                .save(any(Operation.class));
        // never get stored items
        verify(storedItemRepository, never())
                .findByItemAndStorage(any(Item.class), eq(mockStorage));
    }

    @Test
    void processIncome_throwsDocumentAlreadyExists() {
        // Arrange
        // facts
        String documentNumber = "TEST_I001";
        LocalDateTime documentCreated = LocalDateTime.now();
        HashMap<Item, Double> itemsToIncome = new HashMap<>();
        // create income
        Income income = new Income(
                documentNumber,
                documentCreated,
                mockStorage.getReferenceEntity().getCode(),
                null
        );
        // always say that document exists
        when(operationDocumentRepository.existsByDocumentEntity_Number(any(String.class)))
                .thenReturn(true);

        // Act + Assert: check if throws
        assertThrows(DocumentAlreadyExistsException.class, () -> service.processIncome(income));
        // verify repository interaction
        // once get storage
        verify(storageRepository, times(1))
                .findByReferenceEntity_Code(mockStorageCode);
        // once check document
        verify(operationDocumentRepository, times(1))
                .existsByDocumentEntity_Number(documentNumber);
        // never save document
        verify(operationDocumentRepository, never())
                .save(any(OperationDocument.class));
        // never save operations
        verify(operationRepository, never())
                .save(any(Operation.class));
        // never get stored items
        verify(storedItemRepository, never())
                .findByItemAndStorage(any(Item.class), eq(mockStorage));
    }

    @Test
    void processSale_correctlySaved() {
        // Arrange
        // facts
        String documentNumber = "TEST_S002";
        LocalDateTime documentCreated = LocalDateTime.now();
        HashMap<Item, Double> itemsToSale = new HashMap<>();
        itemsToSale.put(mockItems.get("ААА000111"), 1.0);
        itemsToSale.put(mockItems.get("БВГ000113"), 100.0);
        // create sale
        var sale = new Sale(
                documentNumber,
                documentCreated,
                mockStorage.getReferenceEntity().getCode(),
                itemsToSale.entrySet().stream()
                        .map(e ->
                                new Sale.Item(e.getKey().getCode(), e.getValue())
                        ).toList()
        );
        when(storedItemRepository
                .existsSufficientQuantityItemAtStorage(any(Item.class), eq(mockStorage), anyDouble())
        ).thenReturn(true);
        when(storedItemRepository.updateDecreaseQuantityByItemAndStorage(anyDouble(), any(Item.class), eq(mockStorage)))
                .thenReturn(1);
        for (var item : itemsToSale.keySet()) {
            double quantity = itemsToSale.get(item);
            when(storedItemRepository.findByItemAndStorage(eq(item), eq(mockStorage)))
                    .thenReturn(Optional.of(new StoredItem(
                            item,
                            mockStorage,
                            mockStoredQuantity - quantity
                    )));
        }
        // mock document
        OperationDocument mockDocument = new OperationDocument();
        mockDocument.setSource(mockStorage);
        mockDocument.getDocumentEntity().setNumber(documentNumber);
        mockDocument.getDocumentEntity().setDocumentDate(documentCreated);
        for (var item : itemsToSale.keySet()) {
            mockDocument.getOperations().add(
                    new Operation(null, item, mockDocument, itemsToSale.get(item))
            );
        }
        when(operationDocumentRepository.existsByDocumentEntity_Number(documentNumber))
                .thenReturn(false);
        // return mock document from repo when save
        when(operationDocumentRepository.save(any(OperationDocument.class)))
                .thenReturn(mockDocument);

        // Act: call service method
        Residual resultResidual =
                service.processSale(sale);

        // Assert: check if returned Residual is correct
        assertResidual(resultResidual, itemsToSale, q -> mockStoredQuantity - q);
        // verify repository interaction
        // once get storage
        verify(storageRepository, times(1))
                .findByReferenceEntity_Code(mockStorageCode);
        // once check document
        verify(operationDocumentRepository, times(1))
                .existsByDocumentEntity_Number(documentNumber);
        // once save document
        verify(operationDocumentRepository, times(1))
                .save(any(OperationDocument.class));
        // save each operation
        verify(operationRepository, times(itemsToSale.size()))
                .save(any(Operation.class));
        // get each stored item
        verify(storedItemRepository, times(itemsToSale.size()))
                .findByItemAndStorage(any(Item.class), eq(mockStorage));
    }

    @Test
    void processSale_throwsNotEnoughStoredQuantity() {
        // Arrange
        // facts
        String documentNumber = "TEST_S002";
        LocalDateTime documentCreated = LocalDateTime.now();
        HashMap<Item, Double> itemsToSale = new HashMap<>();
        itemsToSale.put(mockItems.get("ААА000111"), 1.0);
        itemsToSale.put(mockItems.get("БВГ000113"), 100.0);
        // create sale
        var sale = new Sale(
                documentNumber,
                documentCreated,
                mockStorage.getReferenceEntity().getCode(),
                itemsToSale.entrySet().stream()
                        .map(e ->
                                new Sale.Item(e.getKey().getCode(), e.getValue())
                        ).toList()
        );
        when(storedItemRepository
                .existsSufficientQuantityItemAtStorage(any(Item.class), eq(mockStorage), anyDouble())
        ).thenReturn(false);

        // Act + Assert: check if throws
        assertThrows(NotEnoughStoredQuantityException.class, () -> service.processSale(sale));
        // verify repository interaction
        // once get storage
        verify(storageRepository, times(1))
                .findByReferenceEntity_Code(mockStorageCode);
        // once check quantity
        verify(storedItemRepository, times(1))
                .existsSufficientQuantityItemAtStorage(any(Item.class), eq(mockStorage), anyDouble());
        // once check document
        verify(operationDocumentRepository, times(1))
                .existsByDocumentEntity_Number(documentNumber);
        // once save document
        verify(operationDocumentRepository, times(1))
                .save(any(OperationDocument.class));
        // never save operations
        verify(operationRepository, never())
                .save(any(Operation.class));
        // never get stored items
        verify(storedItemRepository, never())
                .findByItemAndStorage(any(Item.class), eq(mockStorage));
    }

    @Test
    void processMovement_correctlySaved() {
        // Arrange
        // facts
        String documentNumber = "TEST_S002";
        LocalDateTime documentCreated = LocalDateTime.now();
        HashMap<Item, Double> itemsToMove = new HashMap<>();
        itemsToMove.put(mockItems.get("ААА000111"), 1.0);
        itemsToMove.put(mockItems.get("БВГ000113"), 100.0);
        // create movement
        var move = new Movement(
                documentNumber,
                documentCreated,
                mockStorage.getReferenceEntity().getCode(),
                mockStorage.getReferenceEntity().getCode(),
                itemsToMove.entrySet().stream()
                        .map(e ->
                                new Movement.Item(e.getKey().getCode(), e.getValue())
                        ).toList()
        );
        when(storedItemRepository
                .existsSufficientQuantityItemAtStorage(any(Item.class), eq(mockStorage), anyDouble())
        ).thenReturn(true);
        when(storedItemRepository.updateDecreaseQuantityByItemAndStorage(anyDouble(), any(Item.class), eq(mockStorage)))
                .thenReturn(1);
        for (var item : itemsToMove.keySet()) {
            double quantity = itemsToMove.get(item);
            when(storedItemRepository.findByItemAndStorage(eq(item), eq(mockStorage)))
                    .thenReturn(Optional.of(new StoredItem(
                            item,
                            mockStorage,
                            mockStoredQuantity - quantity
                    )));
        }
        // mock document
        OperationDocument mockDocument = new OperationDocument();
        mockDocument.setSource(mockStorage);
        mockDocument.setDestination(mockStorage);
        mockDocument.getDocumentEntity().setNumber(documentNumber);
        mockDocument.getDocumentEntity().setDocumentDate(documentCreated);
        for (var item : itemsToMove.keySet()) {
            mockDocument.getOperations().add(
                    new Operation(null, item, mockDocument, itemsToMove.get(item))
            );
        }
        when(operationDocumentRepository.existsByDocumentEntity_Number(documentNumber))
                .thenReturn(false);
        // return mock document from repo when save
        when(operationDocumentRepository.save(any(OperationDocument.class)))
                .thenReturn(mockDocument);

        // Act: call service method
        Residual resultResidual =
                service.processMovement(move);

        // Assert: check if returned Residual is correct
        assertResidual(resultResidual, itemsToMove, q -> mockStoredQuantity - q);
        // verify repository interaction
        // twice get storage
        verify(storageRepository, times(2))
                .findByReferenceEntity_Code(mockStorageCode);
        // once check document
        verify(operationDocumentRepository, times(1))
                .existsByDocumentEntity_Number(documentNumber);
        // once save document
        verify(operationDocumentRepository, times(1))
                .save(any(OperationDocument.class));
        // save each operation
        verify(operationRepository, times(itemsToMove.size()))
                .save(any(Operation.class));
        // get twice each stored item
        verify(storedItemRepository, times(itemsToMove.size() * 2))
                .findByItemAndStorage(any(Item.class), eq(mockStorage));
    }

    /** Assert that residuals after some operation is correct */
    private void assertResidual(Residual resultResidual,
                                HashMap<Item, Double> itemsToChange,
                                Function<Double, Double> getChangedQuantity
    ) {
        assertNotNull(resultResidual, "Residual exists");
        assertEquals(itemsToChange.size(),
                getIterableCount(resultResidual.getItems()),
                "Residual has correct size"
        );
        resultResidual.getItems().forEach(
                i -> {
                    var mockItem = mockItems.get(i.getCode());
                    assertTrue(itemsToChange.containsKey(mockItem),
                            "Residual item [" + i.getCode() + "] is in operation");
                    assertEquals(getChangedQuantity.apply(itemsToChange.get(mockItem)), i.getQuantity(),
                            "Residual item [" + i.getCode() + "] has correct quantity"
                    );
                }
        );
    }

    /** Helper to get count in iterable */
    private <T> long getIterableCount(Iterable<T> iterable) {
        return StreamSupport.stream(iterable.spliterator(), false).count();
    }
}