package ru.study.dating.model;

import java.util.List;

/** Корневой объект входного и выходного JSON-файла. */
public record NetworkData(List<Profile> profiles) { }
