package ru.study.dating.service;

import ru.study.dating.model.Profile;

/** Рекомендация дружбы: общие знакомые и общие интересы. */
public record Recommendation(Profile profile, int commonFriends, int sharedInterests) { }
