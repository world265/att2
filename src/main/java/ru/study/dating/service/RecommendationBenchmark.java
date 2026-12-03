package ru.study.dating.service;

import ru.study.dating.model.Profile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;

/** Сравнение последовательного и параллельного расчёта на одинаковых входных данных. */
public class RecommendationBenchmark {
    private final SocialNetwork network;

    public RecommendationBenchmark(SocialNetwork network) {
        this.network = network;
    }

    /** Последовательно рассчитывает рекомендации каждому пользователю. */
    public Map<Long, List<Recommendation>> calculateSequential(int limit) {
        Map<Long, List<Recommendation>> result = new LinkedHashMap<>();
        for (Profile profile : network.allProfiles()) {
            result.put(profile.getId(), network.recommendFriends(profile.getId(), limit));
        }
        return result;
    }

    /** Параллельный расчёт без изменения графа; порядок результатов сохраняется. */
    public Map<Long, List<Recommendation>> calculateParallel(int limit, int threads) {
        if (threads <= 0) throw new NetworkException("Количество потоков должно быть положительным");
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            Map<Long, Future<List<Recommendation>>> futures = new LinkedHashMap<>();
            for (Profile profile : network.allProfiles()) {
                long id = profile.getId();
                futures.put(id, pool.submit(() -> network.recommendFriends(id, limit)));
            }
            Map<Long, List<Recommendation>> result = new LinkedHashMap<>();
            for (var entry : futures.entrySet()) {
                result.put(entry.getKey(), entry.getValue().get());
            }
            return result;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Расчёт прерван", ex);
        } catch (ExecutionException ex) {
            throw new IllegalStateException("Ошибка расчёта", ex.getCause());
        } finally {
            pool.shutdownNow();
        }
    }

    /** Выполняет оба алгоритма и проверяет идентичность результата. */
    public Comparison compare(int limit, int threads) {
        long start = System.nanoTime();
        Map<Long, List<Recommendation>> sequential = calculateSequential(limit);
        long sequentialNs = System.nanoTime() - start;

        start = System.nanoTime();
        Map<Long, List<Recommendation>> parallel = calculateParallel(limit, threads);
        long parallelNs = System.nanoTime() - start;

        boolean identical = sameResults(sequential, parallel);
        return new Comparison(sequentialNs, parallelNs, identical, network.size());
    }

    private boolean sameResults(Map<Long, List<Recommendation>> a,
                                Map<Long, List<Recommendation>> b) {
        if (!a.keySet().equals(b.keySet())) return false;
        for (long id : a.keySet()) {
            List<Recommendation> left = a.get(id);
            List<Recommendation> right = b.get(id);
            if (left.size() != right.size()) return false;
            for (int i = 0; i < left.size(); i++) {
                Recommendation x = left.get(i);
                Recommendation y = right.get(i);
                if (x.profile().getId() != y.profile().getId() ||
                    x.commonFriends() != y.commonFriends() ||
                    x.sharedInterests() != y.sharedInterests()) return false;
            }
        }
        return true;
    }

    /** Время обоих методов и факт совпадения результатов. */
    public record Comparison(long sequentialNs, long parallelNs, boolean identical, int users) { }
}
