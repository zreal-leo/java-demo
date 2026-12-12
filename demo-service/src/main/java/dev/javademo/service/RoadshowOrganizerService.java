package dev.javademo.service;

import dev.javademo.api.organizer.Organizer;
import dev.javademo.api.organizer.OrganizerClient;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!provider & !registry & (feign | discovery)")
public class RoadshowOrganizerService {
    private final RoadshowService roadshows;
    private final OrganizerClient catalog;

    public RoadshowOrganizerService(RoadshowService roadshows, OrganizerClient catalog) {
        this.roadshows = roadshows;
        this.catalog = catalog;
    }

    public Organizer findOrganizer(long roadshowId) {
        var roadshow = roadshows.find(roadshowId);
        return catalog.findByCode(roadshow.organizerCode());
    }
}
