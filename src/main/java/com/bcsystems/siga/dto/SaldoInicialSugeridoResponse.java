package com.bcsystems.siga.dto;

public record SaldoInicialSugeridoResponse(
        Integer idCaja,
        String tipoCaja,
        Double saldoInicial
) {}
