package dev.javademo.web;

import dev.javademo.api.CreateRoadshowRequest;
import dev.javademo.api.RoadshowResponse;
import dev.javademo.common.ApiResult;
import dev.javademo.common.PageResult;
import dev.javademo.service.RoadshowService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@Profile("!provider & !registry")
@RequestMapping("/api/roadshows")
class RoadshowController {
    private final RoadshowService roadshows;

    RoadshowController(RoadshowService roadshows) {
        this.roadshows = roadshows;
    }

    @GetMapping
    ApiResult<PageResult<RoadshowResponse>> list(
            @RequestParam(required = false) @Size(max = 120) String keyword,
            @RequestParam(defaultValue = "1") @Positive int page,
            @RequestParam(defaultValue = "10") @Positive @Max(100) int size
    ) {
        return ApiResult.success(roadshows.list(keyword, page, size));
    }

    @GetMapping("/{id}")
    ApiResult<RoadshowResponse> find(@PathVariable @Positive long id) {
        return ApiResult.success(roadshows.find(id));
    }

    @PostMapping
    ResponseEntity<ApiResult<RoadshowResponse>> create(@Valid @RequestBody CreateRoadshowRequest request) {
        var roadshow = roadshows.create(request);
        return ResponseEntity.created(URI.create("/api/roadshows/" + roadshow.id()))
                .body(ApiResult.success(roadshow));
    }
}
