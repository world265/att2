package ru.study.dating.service;

import java.util.Comparator;

/** Strategy: правило сортировки рекомендаций. */
@FunctionalInterface
public interface RecommendationRanking {
    Comparator<Recommendation> comparator();
}
