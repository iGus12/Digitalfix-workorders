package com.digitalfix.workorders.service;

import com.digitalfix.workorders.dto.WorkOrderEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class WorkOrderKafkaProducer {

    private static final Logger log =
            LoggerFactory.getLogger(WorkOrderKafkaProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${digitalfix.kafka.topic}")
    private String topic;

    public WorkOrderKafkaProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper) {

        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publicarEvento(WorkOrderEvent evento) {

        try {
            String mensajeJson =
                    objectMapper.writeValueAsString(evento);

            String clave = String.valueOf(evento.orderId());

            kafkaTemplate.send(topic, clave, mensajeJson)
                    .whenComplete((resultado, error) -> {

                        if (error != null) {
                            log.error(
                                    "[Kafka] Error al publicar evento de orden: {}",
                                    evento.orderId(),
                                    error
                            );
                        } else {
                            log.info(
                                    "[Kafka] Evento {} publicado. Orden: {}, particion: {}, offset: {}",
                                    evento.eventType(),
                                    evento.orderId(),
                                    resultado.getRecordMetadata().partition(),
                                    resultado.getRecordMetadata().offset()
                            );
                        }
                    });

        } catch (JsonProcessingException error) {

            log.error(
                    "[Kafka] Error al serializar evento de orden: {}",
                    evento.orderId(),
                    error
            );

        } catch (RuntimeException error) {

            log.error(
                    "[Kafka] Error al enviar evento de orden: {}",
                    evento.orderId(),
                    error
            );
        }
    }
}