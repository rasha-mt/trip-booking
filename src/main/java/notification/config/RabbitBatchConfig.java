
package com.mentorship.notification_service.config;

import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitBatchConfig {

    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory batchRabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            JacksonJsonMessageConverter messageConverter) {

        var factory = new SimpleRabbitListenerContainerFactory();

        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter);

        // Deliver multiple received messages to one listener invocation.
        factory.setConsumerBatchEnabled(true);
        factory.setBatchListener(true);

        // Flush after reaching 100 messages or waiting 60 seconds.
        factory.setBatchSize(100);
        factory.setReceiveTimeout(60000L);

        // Limit unacknowledged deliveries per consumer.
        factory.setPrefetchCount(100);

        // Acknowledge only after successful listener completion.
        factory.setAcknowledgeMode(AcknowledgeMode.AUTO);

        return factory;
    }
}
