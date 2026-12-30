package com.bcsystems.siga.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public record ConversionInventarioRequest(
        @NotNull Integer idSucursal,
        @NotNull Integer idProductoOrigen,
        @NotNull @DecimalMin("0.01") BigDecimal cantidadOrigen,
        @NotEmpty List<@Valid Destino> destinos,
        String referencia,
        String observacion
) {
    public record Destino(
            @NotNull Integer idProducto,
            @NotNull @DecimalMin("0.01") BigDecimal cantidad,
            @NotNull @DecimalMin("0.000001") BigDecimal factorConversion,
            @DecimalMin("0.00") BigDecimal pesoRealTotal
    ) {}
}
