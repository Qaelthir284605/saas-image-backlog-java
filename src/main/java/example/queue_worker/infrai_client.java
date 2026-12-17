package example.queue_worker;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class InfraiClient {
    private static final String BASE_URL = "https://api.infrai.cc";
    private static final String AUTHORIZATION_SCHEME = "Authorization: Bearer";
    private static final Pattern OK = Pattern.compile("\\\"ok\\\"\\s*:\\s*(true|false)");
    private static final Pattern ERROR_CODE = Pattern.compile("\\\"code\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private static final Pattern ERROR_MESSAGE = Pattern.compile("\\\"message\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"");
    private final HttpClient http;
    private final String key;

    InfraiClient(String key) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.key = key;
    }

    String post(String path, String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .method("POST", HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        String envelope = response.body();
        boolean ok = readOk(envelope);
        if (!ok) {
            throw new InfraiException(read(ERROR_CODE, envelope, "REQUEST_REJECTED"), read(ERROR_MESSAGE, envelope, "Request rejected"), response.statusCode());
        }
        if (response.statusCode() >= 500) {
            throw new IOException("Infrai transport status " + response.statusCode());
        }
        return envelope;
    }

    private static boolean readOk(String json) {
        Matcher matcher = OK.matcher(json);
        return matcher.find() && Boolean.parseBoolean(matcher.group(1));
    }

    private static String read(Pattern pattern, String json, String fallback) {
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1) : fallback;
    }

    static final class InfraiException extends IOException {
        final String code;
        final int status;

        InfraiException(String code, String message, int status) {
            super(message);
            this.code = code;
            this.status = status;
        }
    }
}
