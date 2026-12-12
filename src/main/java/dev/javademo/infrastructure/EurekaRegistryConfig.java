package dev.javademo.infrastructure;

import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@EnableEurekaServer
@Profile("registry")
class EurekaRegistryConfig {
}
