package dev.javademo.catalog;

import dev.javademo.api.organizer.Organizer;
import dev.javademo.common.ApiResult;
import dev.javademo.service.RoadshowOrganizerService;
import feign.FeignException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!provider & !registry & (feign | discovery)")
class OrganizerLookupController {
    private final RoadshowOrganizerService organizers;

    OrganizerLookupController(RoadshowOrganizerService organizers) {
        this.organizers = organizers;
    }

    @GetMapping("/api/roadshows/{id}/organizer")
    ApiResult<Organizer> getOrganizer(@PathVariable long id) {
        return ApiResult.success(organizers.findOrganizer(id));
    }

    @ExceptionHandler(FeignException.class)
    ResponseEntity<ApiResult<Void>> catalogUnavailable() {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(ApiResult.error("CATALOG_UNAVAILABLE", "Could not look up the organizer"));
    }
}
