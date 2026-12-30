package com.bcsystems.siga.dto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record VehiculoResponse(Integer idVehiculo, String placas, String marca, String modelo, String tipo,
                               BigDecimal capacidadKg, String numeroEconomico, Boolean activo, String observaciones,
                               LocalDateTime fechaCreacion) {}
