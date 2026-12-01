package com.larkspan.bridge;

import jakarta.jms.ConnectionFactory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;

@Configuration
public class JmsConfig {

    /**
     * A durable, transacted subscription: orders submitted while the bridge is
     * down wait on the broker, and a message is acknowledged only after Kafka
     * has acknowledged the event.
     */
    @Bean
    public DefaultJmsListenerContainerFactory durableTopicFactory(ConnectionFactory connectionFactory) {
        DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setPubSubDomain(true);
        factory.setSubscriptionDurable(true);
        factory.setClientId("order-events-bridge");
        factory.setSessionTransacted(true);
        factory.setConcurrency("1");
        return factory;
    }
}
