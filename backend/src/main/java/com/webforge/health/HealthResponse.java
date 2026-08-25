package com.webforge.health;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

@JsonPropertyOrder({"status", "service"})
public record HealthResponse(String status, String service) {
}
