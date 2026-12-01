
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

    // Configuracion existente de Workorders
    @Value("${rabbitmq.exchange.main}")
    private String exchangeMain;

    @Value("${rabbitmq.routing.workorders}")
    private String routingWorkorders;

    // Configuracion del microservicio de Notificaciones
    @Value("${rabbitmq.notificaciones.exchange}")
    private String exchangeNotificaciones;

    @Value("${rabbitmq.notificaciones.routing.gmail}")
    private String routingGmail;

    @Value("${rabbitmq.notificaciones.routing.interna}")
    private String routingInterna;

    // Routing key para eventos de dominio
    @Value("${rabbitmq.notificaciones.routing.orden-creada:orden.creada}")
    private String routingOrdenCreada;

    // Publicar evento de dominio OrdenCreada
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

    // Metodo original de Workorders
    // Se eliminara en la tercera correccion
    public void notificarNuevaOrden(String mensaje) {

        rabbitTemplate.convertAndSend(
                exchangeMain,
                routingWorkorders,
                mensaje
        );

        System.out.println(
                "[RabbitMQ] Mensaje enviado a Workorders: " + mensaje
        );
    }

    // Metodo anterior para solicitudes de correo
    // Se conserva temporalmente
    public void enviarNotificacionGmail(String mensajeJson) {

        rabbitTemplate.convertAndSend(
                exchangeNotificaciones,
                routingGmail,
                mensajeJson
        );

        System.out.println(
                "[RabbitMQ] Solicitud enviada a Notificaciones: "
                + mensajeJson
        );
    }

    // Metodo anterior para notificaciones internas
    // Se conserva temporalmente
    public void enviarNotificacionInterna(String mensajeJson) {

        rabbitTemplate.convertAndSend(
                exchangeNotificaciones,
                routingInterna,
                mensajeJson
        );

        System.out.println(
                "[RabbitMQ] Notificacion interna publicada: "
                + mensajeJson
        );
    }
}
