package ru.study.dating.service;

import org.junit.jupiter.api.Test;
import ru.study.dating.model.Profile;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Сценарии надстройки (третья аттестация). */
class CommunitiesAndParallelTest {
    @Test void twoConnectedComponents() {
        assertEquals(List.of(Set.of(1L, 2L, 3L, 4L, 5L), Set.of(6L)),
            TestFixtures.example().findCommunities());
    }
    @Test void isolatedProfileIsCommunity() {
        assertEquals(Set.of(6L), TestFixtures.example().findCommunities().get(1));
    }
    @Test void addingFriendUnitesCommunities() {
        SocialNetwork n = TestFixtures.example();
        n.addFriendship(5, 6);
        assertEquals(1, n.findCommunities().size());
    }
    @Test void emptyNetworkHasNoCommunities() {
        assertTrue(new SocialNetwork(List.of()).findCommunities().isEmpty());
    }
    @Test void singleUserIsOneCommunity() {
        Profile p = TestFixtures.user(1, "А", 20, "Город", Set.of("спорт"));
        assertEquals(List.of(Set.of(1L)), new SocialNetwork(List.of(p)).findCommunities());
    }
    @Test void sequentialReturnsEveryProfile() {
        var result = new RecommendationBenchmark(TestFixtures.example()).calculateSequential(10);
        assertEquals(6, result.size());
    }
    @Test void parallelReturnsEveryProfile() {
        var result = new RecommendationBenchmark(TestFixtures.example()).calculateParallel(10, 3);
        assertEquals(6, result.size());
    }
    @Test void parallelMatchesSequentialByProfileIds() {
        RecommendationBenchmark bench = new RecommendationBenchmark(TestFixtures.example());
        var seq = bench.calculateSequential(10);
        var par = bench.calculateParallel(10, 4);
        for (long id : seq.keySet()) {
            assertEquals(seq.get(id).stream().map(r -> r.profile().getId()).toList(),
                         par.get(id).stream().map(r -> r.profile().getId()).toList());
        }
    }
    @Test void comparisonChecksIdentity() {
        var result = new RecommendationBenchmark(TestFixtures.example()).compare(10, 2);
        assertTrue(result.identical());
        assertEquals(6, result.users());
    }
    @Test void threadsMustBePositive() {
        assertThrows(NetworkException.class,
            () -> new RecommendationBenchmark(TestFixtures.example()).calculateParallel(10, 0));
    }
    @Test void repeatedParallelResultsAreStable() {
        RecommendationBenchmark bench = new RecommendationBenchmark(TestFixtures.example());
        var a = bench.calculateParallel(5, 2);
        var b = bench.calculateParallel(5, 3);
        for (long id : a.keySet()) {
            assertEquals(a.get(id).stream().map(r -> r.profile().getId()).toList(),
                         b.get(id).stream().map(r -> r.profile().getId()).toList());
        }
    }
}
