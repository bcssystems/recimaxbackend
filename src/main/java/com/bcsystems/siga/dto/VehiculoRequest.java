package com.bcsystems.siga.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record VehiculoRequest(@NotBlank String placas, @NotBlank String marca, @NotBlank String modelo,
                              String tipo, @DecimalMin("0.01") BigDecimal capacidadKg, String numeroEconomico,
                              Boolean activo, String observaciones) {}
