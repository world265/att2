package ru.study.dating.service;

import ru.study.dating.model.Profile;

/** Совпадение по интересам и количество общих интересов. */
public record Match(Profile profile, int sharedInterests) { }
