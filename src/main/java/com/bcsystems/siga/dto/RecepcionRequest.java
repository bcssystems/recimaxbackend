package com.bcsystems.siga.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record RecepcionRequest(
        @NotNull Integer idSucursal,
        Integer idCaja,
        Integer idProveedor,
        Integer idTipoPago,
        String nota,
        @NotEmpty List<RecepcionDetalleRequest> detalles,
        List<VentaPagoRequest> pagos
) {
    public RecepcionRequest(Integer idSucursal, Integer idCaja, Integer idProveedor,
                            Integer idTipoPago, String nota,
                            List<RecepcionDetalleRequest> detalles) {
        this(idSucursal, idCaja, idProveedor, idTipoPago, nota, detalles, null);
    }
}
