package fr.iglee42.notenoughchests.utils;

import fr.iglee42.notenoughchests.NotEnoughChests;
import fr.iglee42.notenoughchests.custompack.PathConstant;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

import static fr.iglee42.notenoughchests.NotEnoughChests.WOOD_TYPES;
import static fr.iglee42.notenoughchests.NotEnoughChests.chestTextureIds;

public class RequestsUtils {

    public static final String API_URL = "https://api.iglee.fr/";
    public static boolean API_ONLINE = true;
    private static final int DEFAULT_TIMEOUT = 2000;

    public static HttpURLConnection sendRequest(String subDomain,String method, int timeOut) throws IOException {
        if (timeOut == 0) timeOut = DEFAULT_TIMEOUT;
        URL url = URI.create(API_URL + subDomain).toURL();
        HttpURLConnection con = (HttpURLConnection)url.openConnection();
        con.setRequestMethod(method);
        con.setConnectTimeout(timeOut);
        con.setReadTimeout(1000);
        con.setInstanceFollowRedirects(false);
        return con;
    }

    public static void downloadUsingStream(URL url, File file) throws IOException {
        URLConnection connection = url.openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(30000);
        try (InputStream in = new BufferedInputStream(connection.getInputStream());
             OutputStream out = new FileOutputStream(file)) {
            in.transferTo(out);
        }
    }
    public static void unzip(File zipFile, File destDir) throws IOException {
        Path destPath = destDir.toPath().toAbsolutePath().normalize();

        Files.createDirectories(destPath);

        try (ZipFile zip = new ZipFile(zipFile, StandardCharsets.UTF_8)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();

            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();

                Path outputPath = destPath.resolve(entry.getName()).normalize();

                if (!outputPath.startsWith(destPath)) {
                    throw new IOException("Invalid ZIP entry: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(outputPath);
                } else {
                    Files.createDirectories(outputPath.getParent());

                    try (InputStream in = zip.getInputStream(entry);
                         OutputStream out = Files.newOutputStream(outputPath)) {
                        in.transferTo(out);
                    }
                }
            }
        }
    }

    public static void ping() {
        try {
            HttpURLConnection con = sendRequest("ping","GET",1000);
            API_ONLINE = con.getResponseCode() == 200;
        } catch (IOException e) {
            NotEnoughChests.LOGGER.error("API offline, some features may not work");
        }
    }

    public static void downloadTextures(boolean waitForTextures){
        if (RequestsUtils.API_ONLINE) {
            List<Integer> idsToDownload = new ArrayList<>();
            WOOD_TYPES.forEach(wt -> {
                String abrev = ModAbbreviation.getModAbbreviation(wt.getNamespace());
                Map<String, Integer> ids = new HashMap<>();
                if (chestTextureIds != null)
                    chestTextureIds.asMap().forEach((id, el) -> ids.put(id, el.getAsInt()));
                int id;
                if (abrev.isEmpty()) {
                    id = ids.getOrDefault(wt.getPath(), -1);
                } else {
                    id = ids.getOrDefault(abrev.replace("_", "") + "/" + wt.getPath(), -1);
                }
                idsToDownload.add(id);
            });
            NotEnoughChests.LOGGER.info("{} chests' textures to download !", idsToDownload.size());
            StringBuilder array = new StringBuilder("[");
            for (int i = 0; i < idsToDownload.size(); i++) {
                array.append(idsToDownload.get(i));
                if (i < idsToDownload.size() - 1) array.append(",");
            }
            array.append("]");
            Runnable download = () -> {
                try {
                    URL url = new URL(API_URL + "chestTextures?chests=" + array);
                    File zipFile = new File(PathConstant.ROOT_PATH.toString(), "chests.zip");
                    RequestsUtils.downloadUsingStream(url, zipFile);
                    RequestsUtils.unzip(zipFile, PathConstant.CHEST_TEXTURES_PATH.toFile());
                    NotEnoughChests.LOGGER.info("{} chests' textures downloaded !", idsToDownload.size());
                    if (!waitForTextures) {
                        NotEnoughChests.LOGGER.info("Reload resource packs (F3+T) if chest textures are missing.");
                    }
                } catch (IOException ex) {
                    NotEnoughChests.LOGGER.error("Failed to download chests' textures !", ex);
                }
            };
            if (waitForTextures) {
                download.run();
            } else {
                Thread thread = new Thread(download, "downloadChestTexturesThread");
                thread.setDaemon(true);
                thread.setUncaughtExceptionHandler((t, ex) ->
                        NotEnoughChests.LOGGER.error("Failed to download chests' textures !", ex));
                thread.start();
            }
        } else {
            NotEnoughChests.LOGGER.error("API isn't online, textures can't be downloaded");
        }
    }
}
