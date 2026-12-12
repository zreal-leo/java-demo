package dev.javademo.service.messaging;

import dev.javademo.api.CreateRoadshowRequest;
import dev.javademo.api.RoadshowResponse;
import dev.javademo.service.RoadshowService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:middleware_test;MODE=MySQL",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
@ActiveProfiles({"redis", "rabbit"})
class MiddlewarePracticeTest {
    @Autowired
    private RoadshowService roadshows;

    @Autowired
    private RedisCacheConfiguration redisCache;

    @Autowired
    private TransactionTemplate transactions;

    @MockitoBean
    private RabbitTemplate rabbit;

    @Test
    void cachesRoadshowAsJsonAndPreservesItsFields() {
        var roadshow = new RoadshowResponse(1L, "Demo", "engineering", LocalDateTime.of(2027, 1, 15, 10, 0));
        var codec = redisCache.getValueSerializationPair();

        assertThat(codec.read(codec.write(roadshow))).usingRecursiveComparison().isEqualTo(roadshow);
    }

    @Test
    void sendsCreatedNotificationAfterCommit() {
        var request = new CreateRoadshowRequest("Committed demo", "engineering",
                LocalDateTime.of(2027, 1, 15, 10, 0));

        var roadshow = transactions.execute(status -> {
            var created = roadshows.create(request);
            verifyNoInteractions(rabbit);
            return created;
        });

        verify(rabbit).convertAndSend("", RoadshowMessaging.ROADSHOW_CREATED, roadshow.id().toString());
    }

    @Test
    void skipsNotificationWhenTheTransactionRollsBack() {
        var request = new CreateRoadshowRequest("Rolled back demo", "engineering",
                LocalDateTime.of(2027, 1, 15, 10, 0));

        transactions.executeWithoutResult(status -> {
            roadshows.create(request);
            status.setRollbackOnly();
        });

        verifyNoInteractions(rabbit);
    }
}
