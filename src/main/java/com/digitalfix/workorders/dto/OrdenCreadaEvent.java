
package com.digitalfix.workorders.dto;

public record OrdenCreadaEvent(
        Long ordenId,
        String usuarioId,
        String correoUsuario
) {
}
