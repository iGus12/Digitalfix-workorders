
package com.digitalfix.workorders.controller;

import com.digitalfix.workorders.dto.OrdenCreadaEvent;
import com.digitalfix.workorders.dto.WorkOrderEvent;
import com.digitalfix.workorders.entity.OrderStatus;
import com.digitalfix.workorders.entity.WorkOrder;
import com.digitalfix.workorders.repository.WorkOrderRepository;
import com.digitalfix.workorders.service.WorkOrderProducer;
import com.digitalfix.workorders.service.WorkOrderKafkaProducer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/workorders")
public class WorkOrderController {

    @Autowired
    private WorkOrderRepository repository;

    @Autowired
    private WorkOrderProducer workOrderProducer;

    @Autowired
    private WorkOrderKafkaProducer kafkaProducer;

    @GetMapping
    public List<WorkOrder> getAllOrders() {
        return repository.findAll();
    }

    @PostMapping
    public WorkOrder createOrder(
            @RequestBody WorkOrder order,
            @AuthenticationPrincipal Jwt jwt) {

        String usuarioId = jwt.getSubject();

        System.out.println(
            "[Workorders] Orden solicitada por usuario: " + usuarioId
        );

        // Establecer estado inicial
        if (order.getStatus() == null) {
            order.setStatus(OrderStatus.CREADA);
        }

        // Guardar orden en Oracle
        WorkOrder savedOrder = repository.save(order);

        // Obtener correo del usuario
        String correoUsuario =
                jwt.getClaimAsString("preferred_username");

        // Publicar evento de dominio mediante RabbitMQ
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

        // Publicar evento mediante Kafka
        publicarEventoKafka(
                savedOrder,
                "ORDER_CREATED",
                jwt,
                null
        );

        return savedOrder;
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkOrder> getOrderById(
            @PathVariable Long id) {

        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @RequestBody WorkOrder statusUpdate,
            @AuthenticationPrincipal Jwt jwt) {

        return repository.findById(id).map(order -> {

            if (statusUpdate.getStatus() == OrderStatus.EN_EJECUCION
                    && order.getTechnician() == null) {

                return ResponseEntity.badRequest().body(
                    "Error: No se puede pasar a EN_EJECUCION "
                    + "sin asignar un técnico antes."
                );
            }

            OrderStatus estadoAnterior = order.getStatus();

            order.setStatus(statusUpdate.getStatus());

            if (statusUpdate.getTechnician() != null) {
                order.setTechnician(statusUpdate.getTechnician());
            }

            // Guardar actualizacion en Oracle
            WorkOrder updatedOrder = repository.save(order);

            String tipoEvento = "ORDER_STATUS_UPDATED";
            LocalDateTime fechaCierre = null;

            // Identificar el cierre de una orden
            if (updatedOrder.getStatus() == OrderStatus.CERRADA
                    && estadoAnterior != OrderStatus.CERRADA) {

                tipoEvento = "ORDER_CLOSED";
                fechaCierre = LocalDateTime.now();
            }

            // Publicar actualizacion mediante Kafka
            publicarEventoKafka(
                    updatedOrder,
                    tipoEvento,
                    jwt,
                    fechaCierre
            );

            return ResponseEntity.ok(updatedOrder);

        }).orElse(ResponseEntity.notFound().build());
    }

    // Construir y publicar evento de dominio Kafka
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
