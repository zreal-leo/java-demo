package dev.javademo.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateRoadshowRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Pattern(regexp = "[a-z0-9-]{1,32}") String organizerCode,
        @NotNull LocalDateTime startsAt
) {
}
