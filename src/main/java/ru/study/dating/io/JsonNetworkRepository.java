package ru.study.dating.io;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import ru.study.dating.model.NetworkData;
import ru.study.dating.service.NetworkException;
import ru.study.dating.service.SocialNetwork;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Читает/записывает состояние социальной сети в JSON через Jackson. */
public class JsonNetworkRepository {
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    /** Загружает JSON и проверяет все взаимные ссылки. */
    public SocialNetwork load(Path path) throws IOException {
        if (!Files.isRegularFile(path)) throw new IOException("Не найден файл: " + path);
        NetworkData data = mapper.readValue(path.toFile(), NetworkData.class);
        if (data == null || data.profiles() == null) {
            throw new NetworkException("В JSON отсутствует массив profiles");
        }
        return new SocialNetwork(data.profiles());
    }

    /** Сохраняет текущие профили, связи, фотографии и лайки. */
    public void save(SocialNetwork network, Path path) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        mapper.writeValue(path.toFile(), new NetworkData(network.allProfiles()));
    }
}
