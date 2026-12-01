package com.digitalfix.workorders.config;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // Exchange compartido con el microservicio de Notificaciones
    @Value("${rabbitmq.notificaciones.exchange}")
    private String exchangeNotificaciones;

    // RabbitMQ se mantiene para publicar eventos de dominio
    @Bean
    public DirectExchange notificacionesExchange() {
        return new DirectExchange(exchangeNotificaciones, true, false);
    }
}