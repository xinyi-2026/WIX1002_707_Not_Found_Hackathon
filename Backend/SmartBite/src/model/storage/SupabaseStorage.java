
package model.storage;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public class SupabaseStorage {

    private static final String BUCKET = "smartbite-data";

    private static final String SUPABASE_URL =
            System.getenv("SUPABASE_URL");

    private static final String SUPABASE_KEY =
            System.getenv("SUPABASE_SECRET_KEY");

    private static final HttpClient CLIENT =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(20))
                    .build();

    private static boolean isConfigured() {
        return SUPABASE_URL != null
                && !SUPABASE_URL.isBlank()
                && SUPABASE_KEY != null
                && !SUPABASE_KEY.isBlank();
    }

    private static String objectUrl(String fileName) {
        return SUPABASE_URL.replaceAll("/+$", "")
                + "/storage/v1/object/"
                + BUCKET + "/" + fileName;
    }

    public static void uploadFile(String fileName)
            throws IOException {

        if (!isConfigured()) {
            return;
        }

        Path path = Path.of(fileName);

        if (!Files.exists(path)) {
            throw new IOException(
                    "File not found: " + fileName);
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(objectUrl(fileName)))
                    .header("apikey", SUPABASE_KEY)
                    .header("Authorization",
                            "Bearer " + SUPABASE_KEY)
                    .header("Content-Type", "text/plain")
                    .header("x-upsert", "true")
                    .PUT(HttpRequest.BodyPublishers.ofFile(path))
                    .timeout(Duration.ofSeconds(60))
                    .build();

            HttpResponse<String> response =
                    CLIENT.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IOException(
                        "Supabase upload failed for "
                        + fileName + ": "
                        + response.statusCode()
                        + " " + response.body()
                );
            }

            System.out.println(
                    "Uploaded to Supabase: " + fileName);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(
                    "Upload interrupted: " + fileName, e);
        }
    }

    private static boolean downloadFile(String fileName)
            throws IOException {

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(objectUrl(fileName)))
                    .header("apikey", SUPABASE_KEY)
                    .header("Authorization",
                            "Bearer " + SUPABASE_KEY)
                    .GET()
                    .timeout(Duration.ofSeconds(60))
                    .build();

            HttpResponse<byte[]> response =
                    CLIENT.send(
                            request,
                            HttpResponse.BodyHandlers.ofByteArray()
                    );

            String responseBody = new String(
                    response.body(),
                    java.nio.charset.StandardCharsets.UTF_8
            );

            if (response.statusCode() == 404
                    || responseBody.contains("\"code\":\"NoSuchKey\"")
                    || responseBody.contains("\"error\":\"not_found\"")) {
                System.out.println(
                        "File not found in Supabase: " + fileName
                );
                return false;
            }

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IOException(
                        "Supabase download failed for "
                        + fileName
                        + ": HTTP "
                        + response.statusCode()
                        + " - "
                        + responseBody
                );
            }
            Files.write(Path.of(fileName), response.body());

            System.out.println(
                    "Downloaded from Supabase: " + fileName);

            return true;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(
                    "Download interrupted: " + fileName, e);
        }
    }

    public static void syncFiles(String[] fileNames)
            throws IOException {

        if (!isConfigured()) {
            System.out.println(
                    "Supabase not configured. Using local TXT files.");
            return;
        }

        System.out.println(
                "===== SUPABASE DATA SYNCHRONIZATION =====");

        for (String fileName : fileNames) {

            boolean downloaded = downloadFile(fileName);

            if (!downloaded) {

                File localFile = new File(fileName);

                if (!localFile.exists()) {
                    Files.createFile(localFile.toPath());
                }

                System.out.println(
                        "No cloud copy found. Uploading local file: "
                        + fileName);

                uploadFile(fileName);
            }
        }

        System.out.println(
                "===== SUPABASE SYNCHRONIZATION COMPLETED =====");
    }
}
