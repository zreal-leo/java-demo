package dev.javademo.service.messaging;

import dev.javademo.service.RoadshowCreated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.event.TransactionalEventListener;

@Configuration(proxyBeanMethods = false)
@Profile("rabbit")
class RoadshowMessaging {
    static final String ROADSHOW_CREATED = "java-demo.roadshow.created";
    private static final Logger log = LoggerFactory.getLogger(RoadshowMessaging.class);
    private final RabbitTemplate rabbit;

    RoadshowMessaging(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Bean
    Queue roadshowCreatedQueue() {
        return new Queue(ROADSHOW_CREATED);
    }

    // Commit 后才通知消费者，事件里的路演 ID 此时已经可查。
    @TransactionalEventListener
    public void publish(RoadshowCreated event) {
        try {
            rabbit.convertAndSend("", ROADSHOW_CREATED, Long.toString(event.roadshowId()));
        } catch (AmqpException exception) {
            log.warn("Could not publish the demo notification for roadshow {}", event.roadshowId(), exception);
        }
    }

    @RabbitListener(queues = ROADSHOW_CREATED)
    public void consume(String roadshowId) {
        log.info("Consumed RoadshowCreated event for roadshow {}", roadshowId);
    }
}
