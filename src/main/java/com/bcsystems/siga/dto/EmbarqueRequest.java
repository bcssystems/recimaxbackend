package com.bcsystems.siga.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import com.bcsystems.siga.domain.en.TipoEmbarque;
import java.time.LocalDateTime;
public record EmbarqueRequest(@NotNull Integer idSucursal, @NotNull Integer idVehiculo, @NotNull Integer idConductor,
                              Integer idCliente, TipoEmbarque tipoEmbarque, LocalDateTime fechaProgramada,
                              String destino, String observaciones, @NotEmpty List<@Valid Detalle> detalles) {
    public record Detalle(@NotNull Integer idProducto, @NotNull @DecimalMin("0.01") BigDecimal cantidad,
                          @NotNull @DecimalMin("0.01") BigDecimal pesoLocal,
                          @NotNull @DecimalMin("0.00") BigDecimal importeEsperado) {}
}
