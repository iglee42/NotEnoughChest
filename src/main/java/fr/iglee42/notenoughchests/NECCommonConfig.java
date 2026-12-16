package fr.iglee42.notenoughchests;

import com.google.gson.*;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.*;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class NECCommonConfig {

    private static File configFile;

    public static List<String> modsBlacklist = Arrays.asList("chipped","ars_nouveau","chisel");
    public static boolean waitForTextures = true;




    public static void load() throws IOException {
        configFile = new File(FMLPaths.CONFIGDIR.get().toFile(),"notenoughchest-config.json");
        JsonObject config;
        boolean save = false;
        if (configFile.exists()){
            try (FileReader reader = new FileReader(configFile)) {
                config = new Gson().fromJson(reader, JsonObject.class);
            }
            modsBlacklist = config.getAsJsonArray("blacklistedMods").asList().stream().map(JsonElement::getAsString).collect(Collectors.toList());
        } else {
            config = new JsonObject();
            JsonArray blacklist = new JsonArray();
            modsBlacklist.forEach(blacklist::add);
            config.add("blacklistedMods",blacklist);
            save = true;
        }
        if (config.has("waitForTextures")) {
            JsonElement value = config.get("waitForTextures");
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
                throw new IOException("waitForTextures must be a boolean in " + configFile);
            }
            waitForTextures = value.getAsBoolean();
        } else {
            config.addProperty("waitForTextures", waitForTextures);
            save = true;
        }
        if (save) {
            try (FileWriter writer = new FileWriter(configFile)) {
                writer.write(new GsonBuilder().setPrettyPrinting().create().toJson(config));
            }
        }
    }
}
