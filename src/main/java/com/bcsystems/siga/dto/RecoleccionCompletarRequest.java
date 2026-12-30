package com.bcsystems.siga.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record RecoleccionCompletarRequest(@NotNull @DecimalMin("0.01") BigDecimal pesoReal,@NotNull @DecimalMin("0.00") BigDecimal precioFinal,Integer idTipoPago,String comentarios){}
