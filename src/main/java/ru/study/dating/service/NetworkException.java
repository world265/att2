package ru.study.dating.service;

/** Ошибка модели: несуществующий пользователь, недопустимое действие или битые ссылки. */
public class NetworkException extends IllegalArgumentException {
    public NetworkException(String message) { super(message); }
}
