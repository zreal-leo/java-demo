package dev.javademo.catalog;

import dev.javademo.api.organizer.Organizer;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Profile("provider & !registry")
class OrganizerProviderController {
    private static final Map<String, String> NAMES = Map.of(
            "engineering", "Engineering Team",
            "frontend", "Frontend Team"
    );

    @GetMapping("/internal/organizers/{code}")
    ResponseEntity<Organizer> findByCode(@PathVariable String code) {
        String name = NAMES.get(code);
        return name == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(new Organizer(code, name));
    }
}
