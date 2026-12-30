package com.bcsystems.siga.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record RecoleccionRequest(@NotNull Integer idSucursal,@NotNull Integer idCliente,@NotBlank String direccion,
 @NotNull Integer idProducto,Integer idVehiculo,Integer idChofer,@NotNull @DecimalMin("0.00") BigDecimal precioPactado,
 @NotNull @DecimalMin("0.01") BigDecimal pesoEstimado,LocalDateTime fechaEstimada,String comentarios){}
