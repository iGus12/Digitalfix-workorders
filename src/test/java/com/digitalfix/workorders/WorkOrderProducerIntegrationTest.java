package com.digitalfix.workorders;

import com.digitalfix.workorders.dto.OrdenCreadaEvent;
import com.digitalfix.workorders.service.WorkOrderProducer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class WorkOrderProducerIntegrationTest {

    @Autowired
    private WorkOrderProducer workOrderProducer;

    @Test
    void publicarEventoOrdenCreada() {

        // Crear un evento de prueba
        OrdenCreadaEvent evento = new OrdenCreadaEvent(
                15L,
                "usuario-prueba",
                "prueba@ejemplo.com"
        );

        // Publicar el evento mediante RabbitMQ
        workOrderProducer.publicarOrdenCreada(evento);
    }
}