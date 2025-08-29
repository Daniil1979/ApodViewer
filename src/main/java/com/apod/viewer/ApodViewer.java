package com.apod.viewer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.http.HttpEntity;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ApodViewer {

    private static final String NASA_APOD_URL = "https://api.nasa.gov/planetary/apod?api_key=ieQEzBTOBYa14YKs6Xh8GPTcJJUdN7V1X5oPgKwk";

    public static void main(String[] args) {
        try (CloseableHttpClient httpClient = createHttpClient()) {

            System.out.println("APOD Viewer: загрузка сегодняшней астрономической картинки...");

            HttpGet request = new HttpGet(NASA_APOD_URL);
            try (CloseableHttpResponse response = httpClient.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();
                if (statusCode != 200) {
                    System.err.println("Ошибка: получен статус " + statusCode);
                    return;
                }

                HttpEntity entity = response.getEntity();
                if (entity == null) {
                    System.err.println("Пустой ответ от сервера.");
                    return;
                }

                ObjectMapper mapper = new ObjectMapper();
                ApodResponse apod = mapper.readValue(entity.getContent(), ApodResponse.class);
                System.out.println("Загружено: " + apod);

                if ("image".equals(apod.getMedia_type())) {
                    downloadImage(httpClient, apod.getUrl(), apod.getTitle(), apod.getDate());
                } else if ("video".equals(apod.getMedia_type())) {
                    System.out.println("Сегодняшний APOD — видео: " + apod.getUrl());
                    System.out.println("Откройте ссылку в браузере: " + apod.getUrl());
                } else {
                    System.out.println("Неизвестный тип медиа: " + apod.getMedia_type());
                }

            }

        } catch (Exception e) {
            System.err.println("Произошла ошибка:");
            e.printStackTrace();
        }
    }

    private static CloseableHttpClient createHttpClient() {
        RequestConfig config = RequestConfig.custom()
                .setConnectTimeout(5000)
                .setSocketTimeout(30000)
                .setRedirectsEnabled(true)
                .build();

        return HttpClientBuilder.create()
                .setDefaultRequestConfig(config)
                .build();
    }

    private static void downloadImage(CloseableHttpClient httpClient, String imageUrl, String title, String date) throws IOException {
        String fileName = extractFileName(imageUrl);
        Path outputPath = Paths.get(fileName);

        System.out.println("Скачивание изображения: " + imageUrl);
        System.out.println("Имя файла: " + fileName);

        HttpGet imageRequest = new HttpGet(imageUrl);
        try (CloseableHttpResponse response = httpClient.execute(imageRequest)) {
            if (response.getStatusLine().getStatusCode() != 200) {
                System.err.println("Ошибка при скачивании: " + response.getStatusLine());
                return;
            }

            HttpEntity entity = response.getEntity();
            try (InputStream in = entity.getContent();
                 OutputStream out = Files.newOutputStream(outputPath)) {

                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }

            System.out.println("Успешно сохранено: " + outputPath.toAbsolutePath());
            System.out.println("Название: " + title);
            System.out.println("Дата: " + date);
        }
    }

    private static String extractFileName(String url) {
        try {
            String path = new URL(url).getPath();
            String fileName = Paths.get(path).getFileName().toString();
            if (!fileName.contains(".")) {
                if (url.toLowerCase().contains(".jpg") || url.contains(".jpeg"))
                    return "apod_" + System.currentTimeMillis() + ".jpg";
                if (url.toLowerCase().contains(".png")) return "apod_" + System.currentTimeMillis() + ".png";
                return "apod_image.dat";
            }
            return fileName;
        } catch (Exception e) {
            return "apod_fallback_" + System.currentTimeMillis() + ".jpg";
        }
    }
}