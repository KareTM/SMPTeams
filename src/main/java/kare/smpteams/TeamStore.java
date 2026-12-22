package kare.smpteams;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

final class TeamStore {
    private static final Gson GSON = new Gson();
    private static final TypeToken<ArrayList<Teams>> TEAM_LIST = new TypeToken<>() {};

    private final Path primary;
    private final Path backup;
    private final Path legacy;
    private final Logger logger;
    private String lastSaved;
    private boolean primaryCurrent;

    TeamStore(Path directory, Logger logger) {
        this.primary = directory.resolve("teams.json");
        this.backup = directory.resolve("teams.json.bak");
        this.legacy = directory.resolve("teams");
        this.logger = logger;
    }

    ArrayList<Teams> load() throws IOException, ClassNotFoundException {
        Files.createDirectories(primary.getParent());
        if (hasData(primary)) {
            try {
                var teams = readJson(primary);
                primaryCurrent = true;
                return teams;
            } catch (IOException invalidPrimary) {
                if (!hasData(backup)) {
                    throw invalidPrimary;
                }
                try {
                    return loadBackup();
                } catch (IOException invalidBackup) {
                    invalidPrimary.addSuppressed(invalidBackup);
                    throw invalidPrimary;
                }
            }
        }
        if (hasData(backup)) {
            return loadBackup();
        }
        if (hasData(legacy)) {
            return readLegacy();
        }
        return new ArrayList<>();
    }

    void save(List<Teams> teams) throws IOException {
        String json = GSON.toJson(teams);
        if (primaryCurrent && json.equals(lastSaved) && Files.isRegularFile(primary)) {
            return;
        }
        if (lastSaved != null) {
            replaceFile(backup, lastSaved);
        }
        replaceFile(primary, json);
        lastSaved = json;
        primaryCurrent = true;
    }

    private ArrayList<Teams> loadBackup() throws IOException {
        var teams = readJson(backup);
        logger.warning("Recovered team data from teams.json.bak.");
        return teams;
    }

    private ArrayList<Teams> readJson(Path file) throws IOException {
        try {
            var teams = GSON.fromJson(Files.readString(file), TEAM_LIST);
            return remember(teams);
        } catch (JsonParseException invalidJson) {
            throw new IOException("Invalid team data in " + file.getFileName(), invalidJson);
        }
    }

    private ArrayList<Teams> readLegacy() throws IOException, ClassNotFoundException {
        try (var input = new ObjectInputStream(Files.newInputStream(legacy))) {
            if (!(input.readObject() instanceof ArrayList<?> stored)) {
                throw new IOException("Invalid legacy team list.");
            }
            var teams = new ArrayList<Teams>(stored.size());
            for (Object entry : stored) {
                if (!(entry instanceof Teams team)) {
                    throw new IOException("Invalid legacy team entry.");
                }
                teams.add(team);
            }
            return remember(teams);
        }
    }

    private ArrayList<Teams> remember(ArrayList<Teams> teams) throws IOException {
        if (teams == null || teams.stream().anyMatch(team -> team == null
                || team.owner == null || team.name == null
                || team.players == null || team.canInvite == null || team.canKick == null)) {
            throw new IOException("Missing required team data.");
        }
        lastSaved = GSON.toJson(teams);
        return teams;
    }

    private static boolean hasData(Path file) throws IOException {
        return Files.exists(file) && Files.size(file) > 0;
    }

    private static void replaceFile(Path file, String contents) throws IOException {
        Path temporary = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temporary, contents);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
