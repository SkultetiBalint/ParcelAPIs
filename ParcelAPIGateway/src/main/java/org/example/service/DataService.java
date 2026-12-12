package org.example.service;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.example.config.GatewayProperties;
import org.example.exception.GatewayErrorCode;
import org.example.exception.GatewayException;
import org.example.web.RequestIdFilter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Kérés-továbbítás a ParcelAPI (data service) felé.
 *
 * <ul>
 *   <li>{@code /gateway-api/v1/<útvonal>?<query>} → {@code <backend>/api/v1/<útvonal>?<query>}</li>
 *   <li>Csak engedélyezett fejlécek mennek tovább (Authorization, Content-Type, Accept,
 *       Accept-Language, X-Request-Id); az X-Forwarded-For a kliens címével bővül.</li>
 *   <li>A backend válasza (státusz, törzs, engedélyezett fejlécek) változtatás nélkül
 *       jut vissza – a 4xx/5xx hibaválaszok is, mert azokat a backend már egységesen
 *       és belső részletek nélkül állítja elő.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class DataService {

    public static final String GATEWAY_PREFIX = "/gateway-api/v1";
    private static final String BACKEND_PREFIX = "/api/v1";

    /** Csak egyszerű útvonal-szegmensek: betű, szám, pont, kötőjel, aláhúzás. */
    private static final Pattern SAFE_PATH = Pattern.compile("^(/[A-Za-z0-9._~-]+)*/?$");

    private static final List<String> FORWARDED_REQUEST_HEADERS = List.of(
            HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_LANGUAGE);

    private static final List<String> FORWARDED_RESPONSE_HEADERS = List.of(
            HttpHeaders.CONTENT_TYPE, HttpHeaders.CONTENT_DISPOSITION, HttpHeaders.RETRY_AFTER,
            HttpHeaders.LOCATION, HttpHeaders.CACHE_CONTROL);

    private final RestClient backendRestClient;
    private final GatewayProperties properties;

    public ResponseEntity<byte[]> forward(HttpServletRequest request) throws IOException {
        URI target = targetUri(request);
        byte[] body = readBody(request);
        HttpMethod method = HttpMethod.valueOf(request.getMethod());

        RestClient.RequestBodySpec spec = backendRestClient.method(method)
                .uri(target)
                .headers(headers -> copyRequestHeaders(request, headers));
        if (body.length > 0) {
            spec.body(body);
        }
        return spec.exchange((clientRequest, clientResponse) -> {
            HttpHeaders responseHeaders = new HttpHeaders();
            for (String name : FORWARDED_RESPONSE_HEADERS) {
                List<String> values = clientResponse.getHeaders().get(name);
                if (values != null) {
                    responseHeaders.put(name, values);
                }
            }
            byte[] responseBody = clientResponse.getBody().readAllBytes();
            return ResponseEntity.status(clientResponse.getStatusCode()).headers(responseHeaders).body(responseBody);
        });
    }

    private URI targetUri(HttpServletRequest request) {
        String uri = request.getRequestURI().substring(request.getContextPath().length());
        String rest = uri.substring(GATEWAY_PREFIX.length());
        if (!SAFE_PATH.matcher(rest).matches() || rest.contains("..")) {
            throw new GatewayException(HttpStatus.BAD_REQUEST, GatewayErrorCode.BAD_REQUEST,
                    "Érvénytelen útvonal.");
        }
        String query = request.getQueryString();
        try {
            return URI.create(properties.backendUrl() + BACKEND_PREFIX + rest + (query != null ? "?" + query : ""));
        } catch (IllegalArgumentException ex) {
            throw new GatewayException(HttpStatus.BAD_REQUEST, GatewayErrorCode.BAD_REQUEST,
                    "Érvénytelen lekérdezési paraméter.");
        }
    }

    private byte[] readBody(HttpServletRequest request) throws IOException {
        long limit = properties.maxBodySize().toBytes();
        if (request.getContentLengthLong() > limit) {
            throw payloadTooLarge();
        }
        byte[] bytes = request.getInputStream().readNBytes((int) Math.min(Integer.MAX_VALUE - 1, limit + 1));
        if (bytes.length > limit) {
            throw payloadTooLarge();
        }
        return bytes;
    }

    private static GatewayException payloadTooLarge() {
        return new GatewayException(HttpStatus.PAYLOAD_TOO_LARGE, GatewayErrorCode.PAYLOAD_TOO_LARGE,
                "A kérés túl nagy.");
    }

    private static void copyRequestHeaders(HttpServletRequest request, HttpHeaders headers) {
        for (String name : FORWARDED_REQUEST_HEADERS) {
            String value = request.getHeader(name);
            if (value != null) {
                headers.set(name, value);
            }
        }
        String requestId = RequestIdFilter.currentRequestId();
        if (requestId != null) {
            headers.set(RequestIdFilter.HEADER, requestId);
        }
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String clientAddress = request.getRemoteAddr();
        headers.set("X-Forwarded-For", forwardedFor == null || forwardedFor.isBlank()
                ? clientAddress
                : forwardedFor + ", " + clientAddress);
        headers.set("X-Forwarded-Proto", request.getScheme());
    }
}
