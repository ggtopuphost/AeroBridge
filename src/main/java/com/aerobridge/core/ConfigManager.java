package com.aerobridge.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file;
    private Settings settings = new Settings();

    public ConfigManager(Path file) { this.file = file; }

    public Settings get() { return settings; }

    public void load() throws IOException {
        if (!Files.exists(file)) { save(); return; }
        try {
            Settings read = GSON.fromJson(Files.readString(file), Settings.class);
            if (read == null) throw new JsonParseException("empty file");
            settings = read.validate();
        } catch (JsonParseException | IllegalArgumentException | NullPointerException e) {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            settings = new Settings();
            save();
        }
    }

    public void save() throws IOException {
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(settings.validate()));
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    public void reset() throws IOException { settings = new Settings(); save(); }

    public void saveProfile(String name) throws IOException {
        Settings copy = GSON.fromJson(GSON.toJson(settings), Settings.class).validate();
        settings.profiles.put(name, copy.modes);
        save();
    }

    public boolean loadProfile(String name) throws IOException {
        var p = settings.profiles.get(name);
        if (p == null) return false;
        Settings holder = new Settings();
        holder.modes.clear();
        holder.modes.putAll(p);
        settings.modes = GSON.fromJson(GSON.toJson(holder), Settings.class).validate().modes;
        save();
        return true;
    }
}
