package com.bcsystems.siga.dto;
import com.bcsystems.siga.domain.en.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
public record EmbarqueResponse(Integer idEmbarque, String folio, Integer idSucursal, String sucursalNombre,
    Integer idVehiculo, String vehiculo, Integer idConductor, String conductor, Integer idCliente, String cliente,
    TipoEmbarque tipoEmbarque, String destino, EstadoEmbarque estado, LocalDateTime fechaProgramada,
    LocalDateTime fechaSalida, LocalDateTime fechaRecepcion, BigDecimal pesoLocalTotal, BigDecimal importeEsperado,
    BigDecimal pesoRealTotal, BigDecimal importeReal, BigDecimal mermaPeso, BigDecimal diferenciaImporte,
    BigDecimal descuentos, String observaciones, List<Detalle> detalles) {
    public record Detalle(Integer idDetalle, Integer idProducto, String producto, String unidadMedida, BigDecimal cantidad,
                          BigDecimal pesoLocal, BigDecimal importeEsperado, BigDecimal pesoReal, BigDecimal importeReal,
                          BigDecimal mermaPeso, BigDecimal diferenciaImporte) {}
}
