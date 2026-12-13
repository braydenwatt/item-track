package com.arco.stattrack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

public final class StatTrackConfig {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("stattrack.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static int defaultLimit = -1;

    private record Settings(Integer defaultLimit) {}

    private StatTrackConfig() {}

    static void load() {
        if (Files.notExists(PATH)) return;
        try (var reader = Files.newBufferedReader(PATH)) {
            var settings = GSON.fromJson(reader, Settings.class);
            if (settings != null && settings.defaultLimit() != null && settings.defaultLimit() >= -1) {
                defaultLimit = settings.defaultLimit();
            }
        } catch (IOException | JsonParseException e) {
            ItemLore.LOGGER.warn("Could not read the StatTrack limit; using unlimited", e);
        }
    }

    public static int defaultLimit() {
        return defaultLimit;
    }

    static void save(int limit) throws IOException {
        Files.createDirectories(PATH.getParent());
        Path temporary = Files.createTempFile(PATH.getParent(), "stattrack-", ".tmp");
        try {
            Files.writeString(temporary, GSON.toJson(new Settings(limit)) + "\n");
            try {
                Files.move(temporary, PATH, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        defaultLimit = limit;
    }
}
