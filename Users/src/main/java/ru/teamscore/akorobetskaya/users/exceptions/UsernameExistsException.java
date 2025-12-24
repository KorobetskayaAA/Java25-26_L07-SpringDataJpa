package ru.teamscore.akorobetskaya.users.exceptions;

public class UsernameExistsException extends RuntimeException {
    public UsernameExistsException(String username) {
        super(String.format("Пользователь с именем %s уже существует", username));
    }
}