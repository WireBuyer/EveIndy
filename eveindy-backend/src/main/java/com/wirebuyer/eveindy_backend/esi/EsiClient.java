package com.wirebuyer.eveindy_backend.esi;

import com.wirebuyer.eveindy_backend.esi.dto.AdjustedPrice;
import com.wirebuyer.eveindy_backend.esi.dto.EsiResponse;
import com.wirebuyer.eveindy_backend.esi.dto.IndustrySystem;
import com.wirebuyer.eveindy_backend.esi.dto.MarketOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// TODO: save each response's ETag and send it as If-None-Match, so unchanged data returns a cheaper 304
// TODO: consider making this its own service that the backend depends on to start. only starts once all files are written and ready (1-2 min startup time if fetching)

// Calls ESI. Most routes use a token bucket (429 when empty). Errors from all routes also count toward
// the error limit, and once it's used up ESI returns 420 on every route.
@Component
public class EsiClient {

    private static final String BASE_URL = "https://esi.evetech.net";
    // ESI answers as each route behaved on this date
    private static final String COMPATIBILITY_DATE = "2026-12-02";

    // stop when less than 10% of a token bucket is left
    private static final double MIN_REMAINING_SHARE = 0.10;
    // stop when fewer than 10 of the 100 errors per minute are left
    private static final int MIN_ERRORS_REMAINING = 10;
    // ESI's non-standard status when the error limit is used up
    private static final int ERROR_LIMITED = 420;
    // tries per region before a market fetch gives up
    private static final int MARKET_FETCH_ATTEMPTS = 3;

    private final RestClient restClient;

    // no ESI calls before this time; saved to the file so a restart keeps waiting
    private volatile Instant blockedUntil;
    private final Path blockedUntilFile;

    public EsiClient(RestClient.Builder restClientBuilder, @Value("${app.esi.user-agent}") String userAgent,
                     @Value("${app.esi.data-dir}") Path dataDir) {
        this.restClient = restClientBuilder
                .baseUrl(BASE_URL)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .defaultHeader("X-Compatibility-Date", COMPATIBILITY_DATE)
                .build();
        this.blockedUntilFile = dataDir.resolve("esi-blocked-until.txt");
        this.blockedUntil = readBlockedUntil(blockedUntilFile);
    }

    // A mismatch means ESI just refreshed, so starting over right away gives a full cache window to fetch in.
    public EsiResponse<List<MarketOrder>> getMarketOrders(int regionID) {
        for (int attempt = 1; ; attempt++) {
            try {
                return getMarketOrderSnapshot(regionID);
            } catch (SnapshotChangedException exception) {
                if (attempt == MARKET_FETCH_ATTEMPTS) {
                    throw exception;
                }
            }
        }
    }

    // all pages of one region from the same ESI refresh
    private EsiResponse<List<MarketOrder>> getMarketOrderSnapshot(int regionID) {
        List<MarketOrder> orders = new ArrayList<>();
        Instant expires = null;
        String lastModified = null;
        int pageCount = 1;
        for (int page = 1; page <= pageCount; page++) {
            ResponseEntity<MarketOrder[]> response;
            try {
                response = get(MarketOrder[].class,
                        "/markets/{regionID}/orders?order_type=all&page={page}", regionID, page);
            } catch (HttpClientErrorException.NotFound exception) {
                // page 1 said this page exists, so a 404 means ESI refreshed to fewer pages
                if (page == 1) {
                    throw exception;
                }
                throw new SnapshotChangedException(regionID);
            }
            HttpHeaders headers = response.getHeaders();

            // a changed Last-Modified means ESI refreshed mid-fetch and the pages would mix two snapshots
            if (page == 1) {
                pageCount = Integer.parseInt(headers.getFirst("X-Pages"));
                lastModified = headers.getFirst(HttpHeaders.LAST_MODIFIED);
                expires = Instant.ofEpochMilli(headers.getExpires());
            } else if (!lastModified.equals(headers.getFirst(HttpHeaders.LAST_MODIFIED))) {
                throw new SnapshotChangedException(regionID);
            }
            orders.addAll(Arrays.asList(response.getBody()));
        }
        return new EsiResponse<>(orders, expires);
    }

    public EsiResponse<List<AdjustedPrice>> getAdjustedPrices() {
        ResponseEntity<AdjustedPrice[]> response = get(AdjustedPrice[].class, "/markets/prices");
        return new EsiResponse<>(Arrays.asList(response.getBody()),
                Instant.ofEpochMilli(response.getHeaders().getExpires()));
    }

    public EsiResponse<List<IndustrySystem>> getSystemIndices() {
        ResponseEntity<IndustrySystem[]> response = get(IndustrySystem[].class, "/industry/systems");
        return new EsiResponse<>(Arrays.asList(response.getBody()),
                Instant.ofEpochMilli(response.getHeaders().getExpires()));
    }

    // every ESI call goes through here so the block and limit checks apply to all routes
    private <T> ResponseEntity<T> get(Class<T> type, String uri, Object... uriVariables) {
        if (Instant.now().isBefore(blockedUntil)) {
            throw new IllegalStateException("ESI calls blocked until " + blockedUntil);
        }
        try {
            ResponseEntity<T> response = restClient.get()
                    .uri(uri, uriVariables)
                    .retrieve()
                    .toEntity(type);
            checkLimits(response.getHeaders());
            return response;
        } catch (RestClientResponseException exception) {
            // covers 4xx and 5xx; errors are what use up the error limit, so their headers must be checked too
            HttpHeaders headers = exception.getResponseHeaders();
            if (headers == null) {
                throw exception;
            }
            checkLimits(headers);
            // block for as long as ESI says to wait
            if (exception.getStatusCode().value() == 429) {
                block(Instant.now().plusSeconds(Long.parseLong(headers.getFirst(HttpHeaders.RETRY_AFTER))));
            } else if (exception.getStatusCode().value() == ERROR_LIMITED) {
                block(Instant.now().plusSeconds(Long.parseLong(headers.getFirst("X-Esi-Error-Limit-Reset"))));
            }
            throw exception;
        }
    }

    // blocks later calls when a limit is nearly used up; a route sends only one of the two header sets
    private void checkLimits(HttpHeaders headers) {
        String remaining = headers.getFirst("X-Ratelimit-Remaining");
        if (remaining != null) {
            // tokens per window, e.g. "12000/15m" or "150/1h"
            String limit = headers.getFirst("X-Ratelimit-Limit");
            int maxTokens = Integer.parseInt(limit.substring(0, limit.indexOf('/')));
            if (Integer.parseInt(remaining) < maxTokens * MIN_REMAINING_SHARE) {
                // spent tokens come back one window after they were spent
                block(Instant.now().plus(parseWindow(limit.substring(limit.indexOf('/') + 1))));
            }
        }

        String errorsRemaining = headers.getFirst("X-Esi-Error-Limit-Remain");
        if (errorsRemaining != null && Integer.parseInt(errorsRemaining) < MIN_ERRORS_REMAINING) {
            block(Instant.now().plusSeconds(Long.parseLong(headers.getFirst("X-Esi-Error-Limit-Reset"))));
        }
    }

    // "15m" -> 15 minutes, "1h" -> 1 hour. ESI only uses m and h
    private static Duration parseWindow(String window) {
        long amount = Long.parseLong(window.substring(0, window.length() - 1));
        return switch (window.charAt(window.length() - 1)) {
            case 'm' -> Duration.ofMinutes(amount);
            case 'h' -> Duration.ofHours(amount);
            default -> throw new IllegalArgumentException("Unknown ESI rate limit window: " + window);
        };
    }

    private void block(Instant until) {
        blockedUntil = until;
        try {
            Files.writeString(blockedUntilFile, until.toString());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    // a missing or unreadable file means not blocked
    private static Instant readBlockedUntil(Path file) {
        try {
            return Files.exists(file) ? Instant.parse(Files.readString(file).strip()) : Instant.MIN;
        } catch (IOException | DateTimeParseException exception) {
            return Instant.MIN;
        }
    }

    // ESI refreshed a region's market data partway through its pages
    private static class SnapshotChangedException extends IllegalStateException {
        SnapshotChangedException(int regionID) {
            super("ESI market data for region " + regionID + " changed mid-fetch");
        }
    }
}
