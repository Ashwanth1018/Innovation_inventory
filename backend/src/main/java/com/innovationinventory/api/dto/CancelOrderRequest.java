package com.innovationinventory.api.dto;

import jakarta.validation.constraints.Size;

public record CancelOrderRequest(
        @Size(max = 255) String reason) {
}
