package com.digitalfix.workorders.service;

import com.digitalfix.workorders.dto.OrdenCreadaEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class WorkOrderProducer {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    // Exchange utilizado para publicar eventos hacia Notificaciones
    @Value("${rabbitmq.notificaciones.exchange}")
    private String exchangeNotificaciones;

    // Routing key del evento de dominio OrdenCreada
    @Value("${rabbitmq.notificaciones.routing.orden-creada:orden.creada}")
    private String routingOrdenCreada;

    // Publicar el evento de dominio OrdenCreada
    public void publicarOrdenCreada(OrdenCreadaEvent evento) {

        try {
            String mensajeJson =
                    objectMapper.writeValueAsString(evento);

            rabbitTemplate.convertAndSend(
                    exchangeNotificaciones,
                    routingOrdenCreada,
                    mensajeJson
            );

            System.out.println(
                    "[RabbitMQ] Evento OrdenCreada publicado. Orden ID: "
                    + evento.ordenId()
            );

        } catch (JsonProcessingException error) {
            throw new IllegalStateException(
                    "No se pudo serializar el evento OrdenCreada",
                    error
            );
        }
    }
}