package ru.teamscore.akorobetskaya.storage.model.exceptions;

public class DocumentAlreadyExistsException extends RuntimeException {
    private String documentNumber;

    public DocumentAlreadyExistsException(String documentNumber) {
        super(String.format("Документ с номером %s уже существует", documentNumber));
        this.documentNumber = documentNumber;
    }
}
