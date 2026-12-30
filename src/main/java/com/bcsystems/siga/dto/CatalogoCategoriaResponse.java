package com.bcsystems.siga.dto;

public record CatalogoCategoriaResponse(
        Integer idCategoria,
        String nombre,
        String descripcion,
        Double precioCompra,
        Double precioVenta,
        Double precioEmbarque
) {}
