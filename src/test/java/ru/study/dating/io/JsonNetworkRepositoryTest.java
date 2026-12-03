package ru.study.dating.io;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.study.dating.model.Profile;
import ru.study.dating.service.NetworkException;
import ru.study.dating.service.SocialNetwork;
import ru.study.dating.service.TestFixtures;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** JSON, контроль ссылочной целостности и сохранение изменений. */
class JsonNetworkRepositoryTest {
    @TempDir Path temp;
    private final JsonNetworkRepository repo = new JsonNetworkRepository();

    @Test void jsonRoundTripPreservesUsers() throws IOException {
        Path json = temp.resolve("network.json");
        repo.save(TestFixtures.example(), json);
        SocialNetwork result = repo.load(json);
        assertEquals(6, result.size());
    }
    @Test void jsonRoundTripPreservesFriendships() throws IOException {
        Path json = temp.resolve("network.json");
        repo.save(TestFixtures.example(), json);
        assertEquals(Set.of(2L, 3L), repo.load(json).requireProfile(1).getFriendIds());
    }
    @Test void jsonRoundTripPreservesLikes() throws IOException {
        Path json = temp.resolve("network.json");
        SocialNetwork network = TestFixtures.example();
        network.likePhoto(2, 101);
        repo.save(network, json);
        assertEquals(Set.of(2L), repo.load(json).requireProfile(1)
            .getPhotos().get(0).getLikedBy());
    }
    @Test void jsonRoundTripPreservesContacts() throws IOException {
        Path json = temp.resolve("network.json");
        repo.save(TestFixtures.example(), json);
        assertEquals("telegram", repo.load(json).requireProfile(1)
            .getContacts().get(0).platform());
    }
    @Test void directoriesAreCreatedOnSave() throws IOException {
        Path json = temp.resolve("nested/dir/data.json");
        repo.save(TestFixtures.example(), json);
        assertTrue(Files.exists(json));
    }
    @Test void nonexistentFileThrows() {
        assertThrows(IOException.class, () -> repo.load(temp.resolve("missing.json")));
    }
    @Test void brokenFriendReferenceRejected() throws IOException {
        Path json = temp.resolve("broken.json");
        Files.writeString(json, """
            {"profiles": [{"id":1,"name":"А","age":22,"city":"Москва",
                "interests":[],"contacts":[],"friendIds":[999],"photos":[]}]}
            """);
        assertThrows(NetworkException.class, () -> repo.load(json));
    }
    @Test void jsonWithoutProfilesRejected() throws IOException {
        Path json = temp.resolve("missing-fields.json");
        Files.writeString(json, "{}");
        assertThrows(NetworkException.class, () -> repo.load(json));
    }
    @Test void invalidJsonRejected() throws IOException {
        Path json = temp.resolve("invalid.json");
        Files.writeString(json, "not a json");
        assertThrows(IOException.class, () -> repo.load(json));
    }
}
