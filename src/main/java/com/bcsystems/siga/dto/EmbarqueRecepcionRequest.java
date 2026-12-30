package com.bcsystems.siga.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
public record EmbarqueRecepcionRequest(@NotEmpty List<@Valid Detalle> detalles, String observaciones) {
    public record Detalle(@NotNull Integer idDetalle, @NotNull @DecimalMin("0.00") BigDecimal pesoReal,
                          @NotNull @DecimalMin("0.00") BigDecimal importeReal) {}
}
