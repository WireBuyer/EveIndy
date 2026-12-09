package com.wirebuyer.eveindy_backend.esi;

import com.wirebuyer.eveindy_backend.esi.dto.EsiResponse;
import com.wirebuyer.eveindy_backend.industry.AdjustedPrices;
import com.wirebuyer.eveindy_backend.industry.SystemIndices;
import com.wirebuyer.eveindy_backend.industry.domain.Activity;
import com.wirebuyer.eveindy_backend.market.MarketHub;
import com.wirebuyer.eveindy_backend.market.MarketPrices;
import com.wirebuyer.eveindy_backend.market.MarketPrice;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

// Loads the ESI data files on startup, then fetches each data set again when its schedule says it is due.
@Component
public class EsiDataRefresher {

    private static final Logger log = LoggerFactory.getLogger(EsiDataRefresher.class);
    // schedules are in UTC, which is EVE time
    private static final String MARKET_SCHEDULE = "0 0 0,8,16 * * *";
    private static final String INDUSTRY_SCHEDULE = "0 30 */2 * * *";
    private static final Duration FAILURE_RETRY_DELAY = Duration.ofMinutes(15);
    // a scheduled time this soon after the last fetch is skipped, e.g. a catch-up fetch at 07:58 skips 08:00
    private static final Duration MIN_REFRESH_GAP = Duration.ofMinutes(30);

    private final MarketPriceFetcher marketPriceFetcher;
    private final IndustryDataFetcher industryDataFetcher;
    private final MarketPrices marketPrices;
    private final AdjustedPrices adjustedPrices;
    private final SystemIndices systemIndices;
    private final JsonMapper jsonMapper;
    private final boolean refreshEnabled;

    private final DataSet marketPriceData;
    private final DataSet adjustedPriceData;
    private final DataSet systemIndexData;

    public EsiDataRefresher(MarketPriceFetcher marketPriceFetcher, IndustryDataFetcher industryDataFetcher,
                            MarketPrices marketPrices, AdjustedPrices adjustedPrices, SystemIndices systemIndices,
                            JsonMapper jsonMapper, @Value("${app.esi.data-dir}") Path dataDir,
                            @Value("${app.esi.refresh-enabled}") boolean refreshEnabled) throws IOException {
        this.marketPriceFetcher = marketPriceFetcher;
        this.industryDataFetcher = industryDataFetcher;
        this.marketPrices = marketPrices;
        this.adjustedPrices = adjustedPrices;
        this.systemIndices = systemIndices;
        this.jsonMapper = jsonMapper;
        this.refreshEnabled = refreshEnabled;

        Files.createDirectories(dataDir);
        this.marketPriceData = new DataSet(dataDir.resolve("market_prices.json"), MARKET_SCHEDULE);
        this.adjustedPriceData = new DataSet(dataDir.resolve("adjusted_prices.json"), INDUSTRY_SCHEDULE);
        this.systemIndexData = new DataSet(dataDir.resolve("system_indices.json"), INDUSTRY_SCHEDULE);

        // loaded here so the data is in memory before the app takes requests
        load(marketPriceData, new TypeReference<EsiDataFile<Map<MarketHub, Map<Integer, MarketPrice>>>>() {},
                marketPrices::replace);
        load(adjustedPriceData, new TypeReference<EsiDataFile<Map<Integer, Double>>>() {},
                adjustedPrices::replace);
        load(systemIndexData, new TypeReference<EsiDataFile<Map<Integer, Map<Activity, Double>>>>() {},
                systemIndices::replace);
    }

    // runs right after startup, then one minute after each check finishes
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void refreshDueData() {
        if (!refreshEnabled) {
            return;
        }
        // market last: it fetches many pages, and the small industry fetches shouldn't wait behind it
        refreshIfDue(adjustedPriceData, industryDataFetcher::fetchAdjustedPrices, adjustedPrices::replace);
        refreshIfDue(systemIndexData, industryDataFetcher::fetchSystemIndices, systemIndices::replace);
        refreshIfDue(marketPriceData, marketPriceFetcher::fetchPrices, marketPrices::replace);
    }

    // On failure the old data stays in use and the next attempt waits FAILURE_RETRY_DELAY.
    private <T> void refreshIfDue(DataSet dataSet, Supplier<EsiResponse<T>> fetch, Consumer<T> apply) {
        if (!dataSet.isDue(Instant.now())) {
            return;
        }
        Instant start = Instant.now();
        try {
            EsiResponse<T> response = fetch.get();
            EsiDataFile<T> file = new EsiDataFile<>(Instant.now(), response.expires(), response.body());
            write(dataSet.path, file);
            apply.accept(file.data());
            dataSet.lastUpdated = file.lastUpdated();
            dataSet.expires = file.expires();
            log.info("Refreshed {} in {}s", dataSet.path.getFileName(),
                    Duration.between(start, Instant.now()).toMillis() / 1000.0);
        } catch (Exception exception) {
            dataSet.nextAttempt = Instant.now().plus(FAILURE_RETRY_DELAY);
            log.error("Failed to refresh {}, next attempt after {}", dataSet.path, dataSet.nextAttempt, exception);
        }
    }

    // a missing or unreadable file leaves lastUpdated empty, so the first check fetches fresh data
    private <T> void load(DataSet dataSet, TypeReference<EsiDataFile<T>> type, Consumer<T> apply) {
        if (!Files.exists(dataSet.path)) {
            return;
        }
        try (InputStream input = Files.newInputStream(dataSet.path)) {
            EsiDataFile<T> file = jsonMapper.readValue(input, type);
            apply.accept(file.data());
            dataSet.lastUpdated = file.lastUpdated();
            dataSet.expires = file.expires();
        } catch (Exception exception) {
            log.error("Ignoring unreadable {}", dataSet.path, exception);
        }
    }

    // Writes to a temp file first so a crash mid-write never leaves a broken file.
    // Indented so the files are easy to read and diff.
    private void write(Path path, Object data) throws IOException {
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try (OutputStream output = Files.newOutputStream(temp)) {
            jsonMapper.writerWithDefaultPrettyPrinter().writeValue(output, data);
        }
        Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    // What each data file holds. lastUpdated is when we fetched; expires is ESI's cache expiry for the data.
    // public because tests read the data files too.
    public record EsiDataFile<T>(Instant lastUpdated, Instant expires, T data) {}

    // Fetch state for one data file. Only touched by the constructor and the scheduler thread.
    private static class DataSet {
        private final Path path;
        private final CronExpression schedule;
        private Instant lastUpdated;
        private Instant expires;
        private Instant nextAttempt = Instant.MIN;

        DataSet(Path path, String schedule) {
            this.path = path;
            this.schedule = CronExpression.parse(schedule);
        }

        // due when a scheduled time has passed since MIN_REFRESH_GAP after the last fetch, and ESI's cache
        // has expired. A missing expires counts as expired.
        boolean isDue(Instant now) {
            if (now.isBefore(nextAttempt)) {
                return false;
            }
            if (lastUpdated == null) {
                return true;
            }
            Instant nextScheduled = schedule.next(lastUpdated.plus(MIN_REFRESH_GAP).atZone(ZoneOffset.UTC))
                    .toInstant();
            return !nextScheduled.isAfter(now) && (expires == null || !now.isBefore(expires));
        }
    }
}
