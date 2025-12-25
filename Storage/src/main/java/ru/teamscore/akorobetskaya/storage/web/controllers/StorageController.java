package ru.teamscore.akorobetskaya.storage.web.controllers;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.teamscore.akorobetskaya.storage.model.entities.*;
import ru.teamscore.akorobetskaya.storage.model.exceptions.*;
import ru.teamscore.akorobetskaya.storage.model.services.StorageService;
import ru.teamscore.akorobetskaya.storage.web.RequestResult;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StorageController {
    private final StorageService storageService;

    @GetMapping("storage/{code}")
    public RequestResult<Storage> getStorage(@PathVariable("code") String code) {
        Storage storage = storageService.getAllStoredItems(code);
        return RequestResult.success(storage);
    }

    @PostMapping("move")
    public RequestResult<Residual> postMove(@RequestBody Movement movement) {
        return RequestResult.success(storageService.processMovement(movement));
    }

    @PostMapping("sale")
    public RequestResult<Residual> postSale(@RequestBody Sale sale) {
        return RequestResult.success(storageService.processSale(sale));
    }

    @PostMapping("income")
    public RequestResult<Residual> postIncome(@RequestBody Income income) {
        return RequestResult.success(storageService.processIncome(income));
    }

    @ExceptionHandler
    public ResponseEntity<RequestResult<String>> catchResourceNotFoundException(
            NotFoundException ex) {
        System.err.println(ex.getMessage());
        return new ResponseEntity<>(
                RequestResult.fail(ex.getMessage(), null)
                , HttpStatus.NOT_FOUND
        );
    }

    @ExceptionHandler
    public ResponseEntity<RequestResult<String>> catchNotEnoughStoredQuantityException(
            NotEnoughStoredQuantityException ex) {
        System.err.println(ex.getMessage());
        return new ResponseEntity<>(
                RequestResult.fail(ex.getMessage(), null),
                HttpStatus.CONFLICT
        );
    }

    @ExceptionHandler
    public ResponseEntity<RequestResult<String>> catchDocumentAlreadyExistsException(
            DocumentAlreadyExistsException ex) {
        System.err.println(ex.getMessage());
        return new ResponseEntity<>(
                RequestResult.fail(ex.getMessage(), null),
                HttpStatus.CONFLICT
        );
    }
}
