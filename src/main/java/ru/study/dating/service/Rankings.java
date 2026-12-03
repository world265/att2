package ru.study.dating.service;

import java.util.Comparator;

/** Два взаимозаменяемых алгоритма ранжирования (паттерн Strategy). */
public final class Rankings {
    private Rankings() { }

    private static final Comparator<Recommendation> TIE_BREAK =
        Comparator.comparing((Recommendation r) -> r.profile().getName(),
                             String.CASE_INSENSITIVE_ORDER)
                  .thenComparingLong(r -> r.profile().getId());

    public static final RecommendationRanking MUTUAL_FRIENDS_FIRST = () ->
        Comparator.comparingInt(Recommendation::commonFriends).reversed()
                  .thenComparing(Comparator.comparingInt(Recommendation::sharedInterests).reversed())
                  .thenComparing(TIE_BREAK);

    public static final RecommendationRanking SHARED_INTERESTS_FIRST = () ->
        Comparator.comparingInt(Recommendation::sharedInterests).reversed()
                  .thenComparing(Comparator.comparingInt(Recommendation::commonFriends).reversed())
                  .thenComparing(TIE_BREAK);
}
