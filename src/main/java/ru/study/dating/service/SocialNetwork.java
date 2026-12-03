package ru.study.dating.service;

import ru.study.dating.model.Photo;
import ru.study.dating.model.Profile;
import ru.study.dating.model.SocialContact;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Независимая от интерфейса модель социальной сети.
 * Профили — вершины графа, двусторонняя дружба — ребро графа.
 */
public class SocialNetwork {
    private final Map<Long, Profile> profiles = new LinkedHashMap<>();

    /** Создаёт модель и проверяет ссылки между профилями и фотографиями. */
    public SocialNetwork(Collection<Profile> initialProfiles) {
        if (initialProfiles == null) {
            throw new NetworkException("Список пользователей отсутствует");
        }
        for (Profile p : initialProfiles) {
            if (p == null) throw new NetworkException("В списке есть пустой профиль");
            validateProfile(p);
            if (profiles.putIfAbsent(p.getId(), p) != null) {
                throw new NetworkException("Повтор ID пользователя: " + p.getId());
            }
        }
        validateReferences();
    }

    private static boolean empty(String value) {
        return value == null || value.isBlank();
    }

    private void validateProfile(Profile p) {
        if (p.getId() <= 0) throw new NetworkException("ID пользователя должен быть положительным");
        if (empty(p.getName())) throw new NetworkException("У пользователя " + p.getId() + " нет имени");
        if (p.getAge() < 0 || p.getAge() > 120) throw new NetworkException("Недопустимый возраст у " + p.getId());
        if (empty(p.getCity())) throw new NetworkException("У пользователя " + p.getId() + " не указан город");
        if (p.getInterests() == null || p.getFriendIds() == null ||
            p.getPhotos() == null || p.getContacts() == null) {
            throw new NetworkException("У пользователя " + p.getId() + " отсутствует список данных");
        }
        if (p.getInterests().stream().anyMatch(SocialNetwork::empty)) {
            throw new NetworkException("Пустой интерес у пользователя " + p.getId());
        }
        for (SocialContact contact : p.getContacts()) {
            if (contact == null || empty(contact.platform()) || empty(contact.handle())) {
                throw new NetworkException("Некорректный контакт у пользователя " + p.getId());
            }
        }
    }

    private void validateReferences() {
        Set<Long> photoIds = new HashSet<>();
        for (Profile p : profiles.values()) {
            for (Long friendId : p.getFriendIds()) {
                if (friendId == null || friendId == p.getId() || !profiles.containsKey(friendId)) {
                    throw new NetworkException("Недопустимая ссылка на друга у " + p.getId() + ": " + friendId);
                }
                if (!profiles.get(friendId).getFriendIds().contains(p.getId())) {
                    throw new NetworkException("Дружба должна быть взаимной: " + p.getId() + " и " + friendId);
                }
            }
            for (Photo photo : p.getPhotos()) {
                if (photo == null || photo.getId() <= 0 || empty(photo.getUrl()) || photo.getLikedBy() == null) {
                    throw new NetworkException("Некорректная фотография у " + p.getId());
                }
                if (!photoIds.add(photo.getId())) {
                    throw new NetworkException("Повтор ID фотографии: " + photo.getId());
                }
                for (Long likerId : photo.getLikedBy()) {
                    if (likerId == null || !profiles.containsKey(likerId)) {
                        throw new NetworkException("Несуществующий автор лайка " + likerId);
                    }
                }
            }
        }
    }

    /** Ищет пользователя по ID либо выдаёт понятную ошибку. */
    public Profile requireProfile(long id) {
        Profile profile = profiles.get(id);
        if (profile == null) throw new NetworkException("Пользователь " + id + " не найден");
        return profile;
    }

    /** Возвращает профили по возрастанию ID. */
    public List<Profile> allProfiles() {
        return profiles.values().stream().sorted(Comparator.comparingLong(Profile::getId)).toList();
    }

    /** Число профилей в сети. */
    public int size() { return profiles.size(); }

    /** Добавляет взаимную связь между двумя существующими пользователями. */
    public boolean addFriendship(long firstId, long secondId) {
        Profile first = requireProfile(firstId);
        Profile second = requireProfile(secondId);
        if (firstId == secondId) throw new NetworkException("Нельзя добавить самого себя в друзья");
        boolean changed = first.getFriendIds().add(secondId);
        second.getFriendIds().add(firstId);
        return changed;
    }

    /** Возвращает ID общих знакомых двух пользователей в отсортированном порядке. */
    public Set<Long> commonFriendIds(long firstId, long secondId) {
        Profile first = requireProfile(firstId);
        Profile second = requireProfile(secondId);
        Set<Long> common = new TreeSet<>(first.getFriendIds());
        common.retainAll(second.getFriendIds());
        return Collections.unmodifiableSet(common);
    }

    /** Добавляет лайк конкретной фотографии; повторный лайк не учитывается. */
    public boolean likePhoto(long likerId, long photoId) {
        requireProfile(likerId);
        for (Profile owner : profiles.values()) {
            for (Photo photo : owner.getPhotos()) {
                if (photo.getId() == photoId) {
                    return photo.getLikedBy().add(likerId);
                }
            }
        }
        throw new NetworkException("Фотография " + photoId + " не найдена");
    }

    /** Количество общих интересов, независимо от регистра букв и пробелов по краям. */
    public int sharedInterestCount(long firstId, long secondId) {
        return countCommonInterests(requireProfile(firstId), requireProfile(secondId));
    }

    private static int countCommonInterests(Profile first, Profile second) {
        Set<String> normalized = first.getInterests().stream()
            .map(s -> s.trim().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        return (int) second.getInterests().stream()
            .map(s -> s.trim().toLowerCase(Locale.ROOT))
            .filter(normalized::contains).distinct().count();
    }

    /**
     * Поиск новых знакомых по совпадению интересов. Параметры фильтра могут быть null.
     * Уже добавленные друзья и сам пользователь исключаются.
     */
    public List<Match> findMatches(long viewerId, Integer minAge, Integer maxAge,
                                   String city, int limit) {
        Profile viewer = requireProfile(viewerId);
        checkLimit(limit);
        if (minAge != null && (minAge < 0 || minAge > 120)) throw new NetworkException("Неверный минимум возраста");
        if (maxAge != null && (maxAge < 0 || maxAge > 120)) throw new NetworkException("Неверный максимум возраста");
        if (minAge != null && maxAge != null && minAge > maxAge) {
            throw new NetworkException("Минимальный возраст больше максимального");
        }
        Comparator<Match> byMatch = Comparator.comparingInt(Match::sharedInterests).reversed()
            .thenComparing(m -> m.profile().getName(), String.CASE_INSENSITIVE_ORDER)
            .thenComparingLong(m -> m.profile().getId());

        return profiles.values().stream()
            .filter(p -> p.getId() != viewerId && !viewer.getFriendIds().contains(p.getId()))
            .filter(p -> minAge == null || p.getAge() >= minAge)
            .filter(p -> maxAge == null || p.getAge() <= maxAge)
            .filter(p -> city == null || city.isBlank() || p.getCity().equalsIgnoreCase(city.trim()))
            .map(p -> new Match(p, countCommonInterests(viewer, p)))
            .filter(match -> match.sharedInterests() > 0)
            .sorted(byMatch)
            .limit(limit)
            .toList();
    }

    /** Рекомендации «Вы можете знать» по количеству общих знакомых. */
    public List<Recommendation> recommendFriends(long viewerId, int limit) {
        return recommendFriends(viewerId, limit, Rankings.MUTUAL_FRIENDS_FIRST);
    }

    /** Та же выборка с подменяемым правилом ранжирования (Strategy). */
    public List<Recommendation> recommendFriends(long viewerId, int limit,
                                                  RecommendationRanking ranking) {
        Profile viewer = requireProfile(viewerId);
        checkLimit(limit);
        if (ranking == null) throw new NetworkException("Правило ранжирования отсутствует");
        Map<Long, Integer> mutualCounts = new HashMap<>();
        for (long friendId : viewer.getFriendIds()) {
            for (long potentialId : requireProfile(friendId).getFriendIds()) {
                if (potentialId != viewerId && !viewer.getFriendIds().contains(potentialId)) {
                    mutualCounts.merge(potentialId, 1, Integer::sum);
                }
            }
        }
        return mutualCounts.entrySet().stream()
            .map(e -> new Recommendation(requireProfile(e.getKey()), e.getValue(),
                    countCommonInterests(viewer, requireProfile(e.getKey()))))
            .sorted(ranking.comparator())
            .limit(limit).toList();
    }

    /** Находит сообщества как компоненты связности графа дружбы (обход в ширину). */
    public List<Set<Long>> findCommunities() {
        Set<Long> visited = new HashSet<>();
        List<Set<Long>> communities = new ArrayList<>();
        for (Profile start : allProfiles()) {
            if (!visited.add(start.getId())) continue;
            Set<Long> members = new TreeSet<>();
            Deque<Long> queue = new ArrayDeque<>();
            queue.addLast(start.getId());
            while (!queue.isEmpty()) {
                long id = queue.removeFirst();
                members.add(id);
                for (long next : requireProfile(id).getFriendIds()) {
                    if (visited.add(next)) queue.addLast(next);
                }
            }
            communities.add(Collections.unmodifiableSet(members));
        }
        communities.sort(Comparator.<Set<Long>>comparingInt(Set::size).reversed()
                                    .thenComparing(s -> s.iterator().next()));
        return List.copyOf(communities);
    }

    private static void checkLimit(int limit) {
        if (limit < 0) throw new NetworkException("Лимит не может быть отрицательным");
    }
}
