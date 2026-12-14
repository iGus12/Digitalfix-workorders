
package com.digitalfix.workorders.service;

import com.digitalfix.workorders.dto.OrdenCreadaEvent;
import com.digitalfix.workorders.dto.WorkOrderEvent;
import com.digitalfix.workorders.entity.OrderStatus;
import com.digitalfix.workorders.entity.WorkOrder;
import com.digitalfix.workorders.repository.WorkOrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class WorkOrderService {

    private final WorkOrderRepository repository;
    private final WorkOrderProducer workOrderProducer;
    private final WorkOrderKafkaProducer kafkaProducer;

    public WorkOrderService(
            WorkOrderRepository repository,
            WorkOrderProducer workOrderProducer,
            WorkOrderKafkaProducer kafkaProducer) {

        this.repository = repository;
        this.workOrderProducer = workOrderProducer;
        this.kafkaProducer = kafkaProducer;
    }

    public List<WorkOrder> getAllOrders() {
        return repository.findAll();
    }

    public WorkOrder getOrderById(Long id) {

        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Orden no encontrada"
                ));
    }

    public WorkOrder createOrder(WorkOrder order, Jwt jwt) {

        String usuarioId = jwt.getSubject();

        System.out.println(
                "[Workorders] Orden solicitada por usuario: "
                + usuarioId
        );

        if (order.getStatus() == null) {
            order.setStatus(OrderStatus.CREADA);
        }

        WorkOrder savedOrder = repository.save(order);

        String correoUsuario =
                jwt.getClaimAsString("preferred_username");

        // Publicar evento de dominio en RabbitMQ
        OrdenCreadaEvent eventoRabbit = new OrdenCreadaEvent(
                savedOrder.getId(),
                usuarioId,
                correoUsuario
        );

        workOrderProducer.publicarOrdenCreada(eventoRabbit);

        System.out.println(
                "[Workorders] Evento OrdenCreada publicado para orden: "
                + savedOrder.getId()
        );

        // Publicar evento de dominio en Kafka
        publicarEventoKafka(
                savedOrder,
                "ORDER_CREATED",
                jwt,
                null
        );

        return savedOrder;
    }

    public WorkOrder updateOrderStatus(
            Long id,
            WorkOrder statusUpdate,
            Jwt jwt) {

        WorkOrder order = getOrderById(id);

        if (statusUpdate.getStatus() == OrderStatus.EN_EJECUCION
                && order.getTechnician() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se puede pasar a EN_EJECUCION "
                    + "sin asignar un técnico antes."
            );
        }

        OrderStatus estadoAnterior = order.getStatus();

        order.setStatus(statusUpdate.getStatus());

        if (statusUpdate.getTechnician() != null) {
            order.setTechnician(statusUpdate.getTechnician());
        }

        WorkOrder updatedOrder = repository.save(order);

        String tipoEvento = "ORDER_STATUS_UPDATED";
        LocalDateTime fechaCierre = null;

        if (updatedOrder.getStatus() == OrderStatus.CERRADA
                && estadoAnterior != OrderStatus.CERRADA) {

            tipoEvento = "ORDER_CLOSED";
            fechaCierre = LocalDateTime.now();
        }

        publicarEventoKafka(
                updatedOrder,
                tipoEvento,
                jwt,
                fechaCierre
        );

        return updatedOrder;
    }

    private void publicarEventoKafka(
            WorkOrder order,
            String tipoEvento,
            Jwt jwt,
            LocalDateTime fechaCierre) {

        String usuario = "DESCONOCIDO";
        String rol = "SIN_ROL";

        if (jwt != null) {

            usuario = jwt.getClaimAsString("preferred_username");

            if (usuario == null || usuario.isBlank()) {
                usuario = jwt.getSubject();
            }

            List<String> roles =
                    jwt.getClaimAsStringList("roles");

            if (roles != null && !roles.isEmpty()) {
                rol = String.join(",", roles);
            }
        }

        WorkOrderEvent evento = new WorkOrderEvent(
                UUID.randomUUID(),
                tipoEvento,
                order.getId(),
                order.getDescription(),
                order.getStatus() != null
                        ? order.getStatus().name()
                        : null,
                order.getCreatedAt(),
                fechaCierre,
                LocalDateTime.now(),
                usuario,
                rol
        );

        kafkaProducer.publicarEvento(evento);
    }
}
