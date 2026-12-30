package com.bcsystems.siga.dto;
import com.bcsystems.siga.domain.en.EstadoRecoleccion;
import java.math.BigDecimal; import java.time.LocalDateTime;
public record RecoleccionResponse(Integer idRecoleccion,String folio,Integer idCliente,String cliente,String direccion,Integer idProducto,String producto,String unidadMedida,Integer idVehiculo,String vehiculo,Integer idChofer,String chofer,Integer idSucursal,String sucursal,BigDecimal precioPactado,BigDecimal precioFinal,BigDecimal pesoEstimado,BigDecimal pesoReal,BigDecimal importeFinal,LocalDateTime fechaEstimada,LocalDateTime fechaCompletada,EstadoRecoleccion estado,String comentarios,Integer idCompra){}
