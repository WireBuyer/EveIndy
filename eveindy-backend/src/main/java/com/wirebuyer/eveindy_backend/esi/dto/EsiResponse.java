package com.wirebuyer.eveindy_backend.esi.dto;

import java.time.Instant;

// An ESI response body with its Expires time. Don't fetch the same data again before expires.
public record EsiResponse<T>(T body, Instant expires) {}
