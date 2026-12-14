
package com.digitalfix.workorders.controller;

import com.digitalfix.workorders.entity.WorkOrder;
import com.digitalfix.workorders.service.WorkOrderService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;

@RestController
@RequestMapping("/api/workorders")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    public WorkOrderController(
            WorkOrderService workOrderService) {

        this.workOrderService = workOrderService;
    }

    @GetMapping
    public List<WorkOrder> getAllOrders() {

        return workOrderService.getAllOrders();
    }

    @PostMapping
    public WorkOrder createOrder(
            @RequestBody WorkOrder order,
            @AuthenticationPrincipal Jwt jwt) {

        return workOrderService.createOrder(order, jwt);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkOrder> getOrderById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                workOrderService.getOrderById(id)
        );
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<WorkOrder> updateOrderStatus(
            @PathVariable Long id,
            @RequestBody WorkOrder statusUpdate,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                workOrderService.updateOrderStatus(
                        id,
                        statusUpdate,
                        jwt
                )
        );
    }
}
