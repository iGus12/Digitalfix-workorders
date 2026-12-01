
package com.digitalfix.workorders.controller;

import com.digitalfix.workorders.dto.OrdenCreadaEvent;
import com.digitalfix.workorders.entity.OrderStatus;
import com.digitalfix.workorders.entity.WorkOrder;
import com.digitalfix.workorders.repository.WorkOrderRepository;
import com.digitalfix.workorders.service.WorkOrderProducer;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

@RestController
@RequestMapping("/api/workorders")
public class WorkOrderController {

    @Autowired
    private WorkOrderRepository repository;

    @Autowired
    private WorkOrderProducer workOrderProducer;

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

        // Comprobar los datos disponibles en el token de Microsoft
        System.out.println(
            "[Workorders] Tiene preferred_username: "
            + (jwt.getClaimAsString("preferred_username") != null)
        );

        System.out.println(
            "[Workorders] Tiene email: "
            + (jwt.getClaimAsString("email") != null)
        );

        System.out.println(
            "[Workorders] Tiene upn: "
            + (jwt.getClaimAsString("upn") != null)
        );

        // 1. Establecer el estado inicial de la orden
        if (order.getStatus() == null) {
            order.setStatus(OrderStatus.CREADA);
        }

        // 2. Guardar la orden en Oracle
        WorkOrder savedOrder = repository.save(order);

        // 3. Obtener los datos necesarios para el evento
        String correoUsuario =
                jwt.getClaimAsString("preferred_username");

        // 4. Crear el evento de dominio OrdenCreada
        OrdenCreadaEvent evento = new OrdenCreadaEvent(
                savedOrder.getId(),
                usuarioId,
                correoUsuario
        );

        // 5. Publicar el evento mediante RabbitMQ
        workOrderProducer.publicarOrdenCreada(evento);

        System.out.println(
            "[Workorders] Evento OrdenCreada publicado para orden: "
            + savedOrder.getId()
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
            @RequestBody WorkOrder statusUpdate) {

        return repository.findById(id).map(order -> {

            if (statusUpdate.getStatus() == OrderStatus.EN_EJECUCION
                    && order.getTechnician() == null) {

                return ResponseEntity.badRequest().body(
                    "Error: No se puede pasar a EN_EJECUCION "
                    + "sin asignar un técnico antes."
                );
            }

            order.setStatus(statusUpdate.getStatus());

            if (statusUpdate.getTechnician() != null) {
                order.setTechnician(statusUpdate.getTechnician());
            }

            // Guardar la actualización en Oracle
            WorkOrder updatedOrder = repository.save(order);

            // Mantener temporalmente la publicación existente
            // hasta completar las correcciones de RabbitMQ
            workOrderProducer.notificarNuevaOrden(
                "Orden ID: " + updatedOrder.getId()
                + " cambió a estado: " + updatedOrder.getStatus()
            );

            return ResponseEntity.ok(updatedOrder);

        }).orElse(ResponseEntity.notFound().build());
    }
}
