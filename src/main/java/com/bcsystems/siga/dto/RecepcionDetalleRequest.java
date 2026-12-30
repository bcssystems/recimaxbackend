package com.bcsystems.siga.dto;

import jakarta.validation.constraints.NotNull;

public record RecepcionDetalleRequest(
        @NotNull Integer idProducto,
    @NotNull java.math.BigDecimal metros,
        @NotNull Double precioCompra
) {}
