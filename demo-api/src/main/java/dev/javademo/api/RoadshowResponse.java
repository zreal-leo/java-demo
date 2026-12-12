package dev.javademo.api;

import java.time.LocalDateTime;

public record RoadshowResponse(Long id, String title, String organizerCode, LocalDateTime startsAt) {
}
