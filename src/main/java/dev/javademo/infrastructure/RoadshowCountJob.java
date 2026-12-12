package dev.javademo.infrastructure;

import dev.javademo.dao.RoadshowMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@Profile("jobs")
class RoadshowCountJob {
    private static final Logger log = LoggerFactory.getLogger(RoadshowCountJob.class);
    private final RoadshowMapper roadshows;

    RoadshowCountJob(RoadshowMapper roadshows) {
        this.roadshows = roadshows;
    }

    @Scheduled(fixedDelayString = "${demo.jobs.interval:PT30S}")
    void reportCount() {
        log.info("Roadshows in database: {}", roadshows.count(null));
    }
}
