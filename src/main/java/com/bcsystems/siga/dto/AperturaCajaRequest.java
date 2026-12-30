package com.bcsystems.siga.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AperturaCajaRequest(
        @NotNull Double saldoInicial,
        List<FondoInicialCajaRequest> fondos
) {}
