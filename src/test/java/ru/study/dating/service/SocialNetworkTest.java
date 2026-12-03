package ru.study.dating.service;

import org.junit.jupiter.api.Test;
import ru.study.dating.model.Photo;
import ru.study.dating.model.Profile;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Сценарии механики (вторая аттестация). */
class SocialNetworkTest {
    @Test void allSixProfilesLoaded() {
        assertEquals(6, TestFixtures.example().size());
    }
    @Test void profilesReturnedById() {
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L, 6L),
            TestFixtures.example().allProfiles().stream().map(Profile::getId).toList());
    }
    @Test void findExistingProfile() {
        assertEquals("Ира", TestFixtures.example().requireProfile(1).getName());
    }
    @Test void unknownProfileThrows() {
        assertThrows(NetworkException.class, () -> TestFixtures.example().requireProfile(100));
    }
    @Test void detectDuplicateProfileId() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.add(TestFixtures.user(1, "Дубль", 24, "Москва", Set.of("спорт")));
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void detectBrokenFriendId() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.get(0).getFriendIds().add(999L);
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void detectOneWayFriendship() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.get(1).getFriendIds().remove(1L);
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void detectSelfFriendship() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.get(0).getFriendIds().add(1L);
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void detectInvalidAge() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.get(0).setAge(-1);
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void detectEmptyName() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.get(0).setName(" ");
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void detectDuplicatePhotoId() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.get(0).getPhotos().add(new Photo(102, "https://example.org/duplicate"));
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void detectBrokenLikeReference() {
        List<Profile> profiles = TestFixtures.exampleProfiles();
        profiles.get(0).getPhotos().get(0).getLikedBy().add(999L);
        assertThrows(NetworkException.class, () -> new SocialNetwork(profiles));
    }
    @Test void addFriendshipOnBothSides() {
        SocialNetwork n = TestFixtures.example();
        assertTrue(n.addFriendship(1, 4));
        assertTrue(n.requireProfile(1).getFriendIds().contains(4L));
        assertTrue(n.requireProfile(4).getFriendIds().contains(1L));
    }
    @Test void repeatedFriendshipIsNotDuplicated() {
        SocialNetwork n = TestFixtures.example();
        assertFalse(n.addFriendship(1, 2));
        assertEquals(2, n.requireProfile(1).getFriendIds().size());
    }
    @Test void cannotMakeFriendsWithYourself() {
        assertThrows(NetworkException.class, () -> TestFixtures.example().addFriendship(1, 1));
    }
    @Test void commonFriendsAreCorrect() {
        assertEquals(Set.of(3L), TestFixtures.example().commonFriendIds(1, 5));
    }
    @Test void commonFriendsCanBeEmpty() {
        assertTrue(TestFixtures.example().commonFriendIds(1, 6).isEmpty());
    }
    @Test void likesAreUnique() {
        SocialNetwork n = TestFixtures.example();
        assertTrue(n.likePhoto(2, 101));
        assertFalse(n.likePhoto(2, 101));
        assertEquals(1, n.requireProfile(1).getPhotos().get(0).getLikedBy().size());
    }
    @Test void likeUnknownPhotoThrows() {
        assertThrows(NetworkException.class, () -> TestFixtures.example().likePhoto(1, 999));
    }
    @Test void likeFromUnknownUserThrows() {
        assertThrows(NetworkException.class, () -> TestFixtures.example().likePhoto(99, 101));
    }
    @Test void searchRanksByCommonInterests() {
        List<Match> matches = TestFixtures.example().findMatches(1, null, null, null, 10);
        assertEquals(List.of(4L, 5L), matches.stream().map(m -> m.profile().getId()).toList());
        assertEquals(2, matches.get(0).sharedInterests());
    }
    @Test void searchWithCityAndAge() {
        List<Match> matches = TestFixtures.example().findMatches(1, 26, 29, "москва", 10);
        assertEquals(List.of(4L), matches.stream().map(m -> m.profile().getId()).toList());
    }
    @Test void searchExcludesFriendsAndSelf() {
        List<Long> ids = TestFixtures.example().findMatches(1, null, null, null, 10)
            .stream().map(m -> m.profile().getId()).toList();
        assertFalse(ids.contains(1L));
        assertFalse(ids.contains(2L));
        assertFalse(ids.contains(3L));
    }
    @Test void searchRejectsWrongAgeRange() {
        assertThrows(NetworkException.class,
            () -> TestFixtures.example().findMatches(1, 30, 20, null, 10));
    }
    @Test void noMatchesReturnsEmpty() {
        assertTrue(TestFixtures.example().findMatches(6, null, null, null, 10).isEmpty());
    }
    @Test void zeroLimitReturnsEmpty() {
        assertTrue(TestFixtures.example().findMatches(1, null, null, null, 0).isEmpty());
    }
    @Test void recommendationsUseFriendsOfFriends() {
        List<Recommendation> recommended = TestFixtures.example().recommendFriends(1, 10);
        assertEquals(List.of(4L, 5L), recommended.stream().map(r -> r.profile().getId()).toList());
        assertTrue(recommended.stream().allMatch(r -> r.commonFriends() == 1));
    }
    @Test void recommendationsForIsolatedProfileEmpty() {
        assertTrue(TestFixtures.example().recommendFriends(6, 10).isEmpty());
    }
    @Test void recommendationsChangeAfterFriendship() {
        SocialNetwork n = TestFixtures.example();
        n.addFriendship(1, 4);
        assertEquals(List.of(5L), n.recommendFriends(1, 10).stream()
            .map(r -> r.profile().getId()).toList());
    }
    @Test void limitAppliesToRecommendations() {
        assertEquals(1, TestFixtures.example().recommendFriends(1, 1).size());
    }
    @Test void comparatorStrategyCanBeChanged() {
        SocialNetwork n = TestFixtures.example();
        assertEquals(2, n.recommendFriends(1, 2, Rankings.SHARED_INTERESTS_FIRST).size());
    }
    @Test void caseInsensitiveInterests() {
        List<Profile> list = TestFixtures.exampleProfiles();
        list.get(3).getInterests().clear();
        list.get(3).getInterests().add(" JAVA ");
        assertEquals(1, new SocialNetwork(list).sharedInterestCount(1, 4));
    }
    @Test void invalidLimitRejected() {
        assertThrows(NetworkException.class, () -> TestFixtures.example().recommendFriends(1, -1));
    }
}
