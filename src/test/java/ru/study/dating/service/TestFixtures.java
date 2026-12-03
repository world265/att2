package ru.study.dating.service;

import ru.study.dating.model.Photo;
import ru.study.dating.model.Profile;
import ru.study.dating.model.SocialContact;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Детерминированные тестовые данные для проверок модели. */
public final class TestFixtures {
    private TestFixtures() { }

    public static Profile user(long id, String name, int age, String city,
                               Set<String> interests, long... friends) {
        Profile p = new Profile(id, name, age, city, interests);
        for (long friend : friends) p.getFriendIds().add(friend);
        p.getContacts().add(new SocialContact("telegram", "user" + id));
        p.getPhotos().add(new Photo(100 + id, "https://example.org/" + id + ".jpg"));
        return p;
    }

    public static List<Profile> exampleProfiles() {
        return new ArrayList<>(List.of(
            user(1, "Ира", 22, "Москва", Set.of("музыка", "путешествия", "java"), 2, 3),
            user(2, "Катя", 24, "Москва", Set.of("java", "спорт"), 1, 3, 4),
            user(3, "Лена", 23, "Казань", Set.of("музыка", "книги"), 1, 2, 5),
            user(4, "Алина", 27, "Москва", Set.of("путешествия", "java"), 2, 5),
            user(5, "Вера", 20, "Казань", Set.of("музыка", "путешествия"), 3, 4),
            user(6, "Макс", 30, "Самара", Set.of("шахматы"))
        ));
    }

    public static SocialNetwork example() { return new SocialNetwork(exampleProfiles()); }
}
