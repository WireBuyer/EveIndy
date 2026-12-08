package com.wirebuyer.eveindy_backend.esi;

import java.time.Instant;

// What each data file holds. lastUpdated is when we fetched; expires is ESI's cache expiry for the data.
public record EsiDataFile<T>(Instant lastUpdated, Instant expires, T data) {}
