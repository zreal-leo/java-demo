package dev.javademo.catalog;

import dev.javademo.api.organizer.OrganizerClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@EnableFeignClients(clients = OrganizerClient.class)
@Profile("!provider & !registry & (feign | discovery)")
class CatalogFeignConfig {
}
