package dev.javademo.api.organizer;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "organizer-catalog", url = "${demo.catalog-url:http://127.0.0.1:8088}")
public interface OrganizerClient {
    @GetMapping("/internal/organizers/{code}")
    Organizer findByCode(@PathVariable("code") String code);
}
