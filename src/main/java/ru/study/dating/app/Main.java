package ru.study.dating.app;

import ru.study.dating.io.JsonNetworkRepository;
import ru.study.dating.model.Photo;
import ru.study.dating.model.Profile;
import ru.study.dating.service.Match;
import ru.study.dating.service.Recommendation;
import ru.study.dating.service.RecommendationBenchmark;
import ru.study.dating.service.Rankings;
import ru.study.dating.service.SocialNetwork;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/** Консольное приложение; модель ничего не печатает в System.out. */
public class Main {
    private final Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
    private final JsonNetworkRepository repository = new JsonNetworkRepository();
    private SocialNetwork network;

    public static void main(String[] args) {
        Path initialFile = Path.of("data/sample-network.json");
        boolean demo = false;
        for (String arg : args) {
            if (arg.equals("--demo")) demo = true;
            else initialFile = Path.of(arg);
        }
        Main app = new Main();
        try {
            app.network = app.repository.load(initialFile);
            System.out.printf("Загружено профилей: %d (%s)%n", app.network.size(), initialFile);
            if (demo) app.demo();
            else app.loop();
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("Ошибка запуска: " + ex.getMessage());
            System.err.println("Запускайте приложение из корня проекта либо передайте путь к JSON.");
            System.exit(1);
        }
    }

    private void demo() {
        printProfiles();
        System.out.println("\nПоиск знакомств для пользователя 1:");
        printMatches(network.findMatches(1, 18, 30, null, 10));
        System.out.println("\nРекомендации знакомых для пользователя 1:");
        printRecommendations(network.recommendFriends(1, 10));
        printCommunities();
        compareBenchmark();
    }

    private void loop() {
        while (true) {
            System.out.println("\n=== ЗНАКОМСТВА / ВАРИАНТ 25 ===");
            System.out.println("1  — Показать профили");
            System.out.println("2  — Поиск знакомств по интересам, возрасту и городу");
            System.out.println("3  — Показать общих знакомых");
            System.out.println("4  — Рекомендации «Вы можете знать»");
            System.out.println("5  — Добавить дружбу");
            System.out.println("6  — Поставить лайк фотографии");
            System.out.println("7  — Найти сообщества в графе");
            System.out.println("8  — Сравнить однопоточный и параллельный расчёт");
            System.out.println("9  — Сохранить JSON");
            System.out.println("10 — Загрузить JSON");
            System.out.println("11 — Показать фотографии и лайки");
            System.out.println("0  — Выход");
            String command = ask("Выбор");
            try {
                switch (command) {
                    case "1" -> printProfiles();
                    case "2" -> searchMatches();
                    case "3" -> printCommonFriends();
                    case "4" -> showRecommendations();
                    case "5" -> addFriend();
                    case "6" -> addLike();
                    case "7" -> printCommunities();
                    case "8" -> compareBenchmark();
                    case "9" -> save();
                    case "10" -> load();
                    case "11" -> printPhotos();
                    case "0" -> { System.out.println("Завершено."); return; }
                    default -> System.out.println("Нет такого пункта меню.");
                }
            } catch (IllegalArgumentException | IOException ex) {
                System.out.println("Ошибка: " + ex.getMessage());
            }
        }
    }

    private String ask(String question) {
        System.out.print(question + ": ");
        if (!scanner.hasNextLine()) return "0";
        return scanner.nextLine().trim();
    }

    private long askLong(String question) { return Long.parseLong(ask(question)); }
    private int askInt(String question) { return Integer.parseInt(ask(question)); }
    private Integer optionalInt(String question) {
        String s = ask(question + " (пусто = любой)");
        return s.isBlank() ? null : Integer.valueOf(s);
    }

    private void printProfiles() {
        for (Profile p : network.allProfiles()) {
            System.out.printf("%2d %-14s %2d лет, %-18s интересы: %s, друзей: %d, соцсети: %s%n",
                p.getId(), p.getName(), p.getAge(), p.getCity(), p.getInterests(),
                p.getFriendIds().size(), p.getContacts());
        }
    }

    private void searchMatches() {
        long viewerId = askLong("Ваш ID");
        Integer min = optionalInt("Возраст от");
        Integer max = optionalInt("Возраст до");
        String city = ask("Город (пусто = любой)");
        printMatches(network.findMatches(viewerId, min, max, city, 20));
    }

    private void printMatches(List<Match> matches) {
        if (matches.isEmpty()) System.out.println("Совпадений нет.");
        for (Match m : matches) {
            System.out.printf("ID %d: %s (%s, %d лет) — общих интересов: %d%n",
                m.profile().getId(), m.profile().getName(), m.profile().getCity(),
                m.profile().getAge(), m.sharedInterests());
        }
    }

    private void printCommonFriends() {
        long a = askLong("ID первого пользователя");
        long b = askLong("ID второго пользователя");
        Set<Long> common = network.commonFriendIds(a, b);
        System.out.println("Общие знакомые: " + common.stream()
            .map(id -> network.requireProfile(id).getName() + " (" + id + ")").toList());
    }

    private void showRecommendations() {
        long id = askLong("Ваш ID");
        int mode = askInt("Ранжирование (1 — общие знакомые, 2 — интересы)");
        printRecommendations(network.recommendFriends(id, 20,
            mode == 2 ? Rankings.SHARED_INTERESTS_FIRST : Rankings.MUTUAL_FRIENDS_FIRST));
    }

    private void printRecommendations(List<Recommendation> recommendations) {
        if (recommendations.isEmpty()) System.out.println("Рекомендаций нет.");
        for (Recommendation r : recommendations) {
            System.out.printf("ID %d: %s — общих знакомых: %d, общих интересов: %d%n",
                r.profile().getId(), r.profile().getName(), r.commonFriends(), r.sharedInterests());
        }
    }

    private void addFriend() {
        long a = askLong("ID первого пользователя");
        long b = askLong("ID второго пользователя");
        System.out.println(network.addFriendship(a, b) ? "Дружба установлена." : "Уже друзья.");
    }

    private void addLike() {
        long who = askLong("Кто ставит лайк: ID пользователя");
        long photoId = askLong("ID фотографии");
        System.out.println(network.likePhoto(who, photoId) ? "Лайк поставлен." : "Лайк уже был.");
    }

    private void printPhotos() {
        for (Profile p : network.allProfiles()) {
            for (Photo photo : p.getPhotos()) {
                System.out.printf("Фото %d (владелец: %s): %s; лайков: %d, от ID %s%n",
                    photo.getId(), p.getName(), photo.getUrl(),
                    photo.getLikedBy().size(), photo.getLikedBy());
            }
        }
    }

    private void printCommunities() {
        List<Set<Long>> communities = network.findCommunities();
        System.out.println("Сообществ: " + communities.size());
        for (int i = 0; i < communities.size(); i++) {
            System.out.printf("  %d) %s%n", i + 1, communities.get(i).stream()
                .map(id -> network.requireProfile(id).getName()).toList());
        }
    }

    private void compareBenchmark() {
        RecommendationBenchmark.Comparison c = new RecommendationBenchmark(network).compare(10, 4);
        System.out.printf("Профилей: %d. Последовательно: %.3f мс; 4 потока: %.3f мс.%n",
            c.users(), c.sequentialNs() / 1_000_000.0, c.parallelNs() / 1_000_000.0);
        System.out.println("Результаты идентичны: " + (c.identical() ? "ДА" : "НЕТ"));
        System.out.println("На маленькой базе параллельный расчёт может быть медленнее — это нормально.");
    }

    private void save() throws IOException {
        Path path = Path.of(ask("Путь сохранения JSON (например, data/my-network.json)"));
        repository.save(network, path);
        System.out.println("Сохранено в " + path.toAbsolutePath());
    }

    private void load() throws IOException {
        Path path = Path.of(ask("Путь к JSON"));
        SocialNetwork loaded = repository.load(path);
        network = loaded;
        System.out.println("Успешно загружено профилей: " + network.size());
    }
}
