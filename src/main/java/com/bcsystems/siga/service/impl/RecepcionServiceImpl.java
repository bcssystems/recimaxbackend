package com.bcsystems.siga.service.impl;

import com.bcsystems.siga.domain.*;
import com.bcsystems.siga.domain.en.TipoMovimiento;
import com.bcsystems.siga.dto.*;
import com.bcsystems.siga.exception.InvalidEntryException;
import com.bcsystems.siga.exception.NotFoundException;
import com.bcsystems.siga.repository.*;
import com.bcsystems.siga.service.AuditoriaService;
import com.bcsystems.siga.service.RecepcionService;
import com.bcsystems.siga.service.FinanzasService;
import com.bcsystems.siga.domain.en.CajaEstado;
import com.bcsystems.siga.domain.en.TipoMovimientoCaja;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RecepcionServiceImpl implements RecepcionService {

    private final RecepcionRepository recepcionRepository;
    private final RecepcionDetalleRepository recepcionDetalleRepository;
    private final ProveedorRepository proveedorRepository;
    private final SucursalRepository sucursalRepository;
    private final PersonaRepository personaRepository;
    private final ProductoRepository productoRepository;
    private final InventarioSucursalRepository inventarioSucursalRepository;
    private final MovimientoStockRepository movimientoStockRepository;
    private final AuditoriaService auditoriaService;
    private final FinanzasService finanzasService;
    private final CajaRepository cajaRepository;
    private final MovimientoCajaRepository movimientoCajaRepository;
    private final TipoPagoRepository tipoPagoRepository;
    private final FondoCajaInicialRepository fondoCajaInicialRepository;

    @Override
    public List<RecepcionResponse> listar(String search, Integer idSucursal) {
        return recepcionRepository.buscar(search, idSucursal).stream()
                .map(r -> toResponse(r, recepcionDetalleRepository.findByRecepcionIdRecepcion(r.getIdRecepcion())))
                .toList();
    }

    @Override
    public List<RecepcionResponse> listarTodos() {
        return recepcionRepository.findAll().stream()
                .filter(r -> !"ESPERA".equals(r.getEstado()))
                .sorted(Comparator.comparing(Recepcion::getFechaRecepcion).reversed())
                .map(r -> toResponse(r, recepcionDetalleRepository.findByRecepcionIdRecepcion(r.getIdRecepcion())))
                .toList();
    }

    @Override
    public RecepcionResponse obtenerPorId(Integer id) {
        Recepcion recepcion = buscarOExcepcion(id);
        return toResponse(recepcion, recepcionDetalleRepository.findByRecepcionIdRecepcion(id));
    }

    @Override
    @Transactional
    public RecepcionResponse crear(RecepcionRequest request) {
        List<VentaPagoRequest> pagos = request.pagos() == null ? List.of() : request.pagos().stream()
                .filter(p -> p != null && p.monto() != null && p.monto() > 0).toList();
        if (pagos.isEmpty() && request.idTipoPago() != null) {
            pagos = List.of(new VentaPagoRequest(request.idTipoPago(), null, null));
        }
        if (pagos.isEmpty()) throw new InvalidEntryException("El método de pago es obligatorio para finalizar la compra");
        Sucursal sucursal = sucursalRepository.findById(request.idSucursal())
                .orElseThrow(() -> new NotFoundException("Sucursal no encontrada"));
        Caja caja = request.idCaja() != null ? cajaRepository.findById(request.idCaja())
                .orElseThrow(() -> new NotFoundException("Caja no encontrada")) : null;
        if (caja != null) {
            if (caja.getEstado() != CajaEstado.ABIERTA) {
                throw new InvalidEntryException("La caja debe estar abierta para registrar compras");
            }
            if (!caja.getSucursal().getIdSucursal().equals(sucursal.getIdSucursal())) {
                throw new InvalidEntryException("La caja no pertenece a la sucursal seleccionada");
            }
        }
        Proveedor proveedor = request.idProveedor() != null
                ? proveedorRepository.findById(request.idProveedor()).orElse(null) : null;
        Persona persona = obtenerPersonaActual();

        if (request.detalles() == null || request.detalles().isEmpty()) {
            throw new InvalidEntryException("La recepcion debe tener al menos un detalle");
        }

        java.math.BigDecimal cero = java.math.BigDecimal.ZERO;
        TipoPago tipoPagoPrincipal = tipoPagoRepository.findById(pagos.get(0).idTipoPago())
                .orElseThrow(() -> new NotFoundException("Tipo de pago no encontrado"));
        Recepcion recepcion = Recepcion.builder()
                .folio(generarFolio())
                .proveedor(proveedor)
                .sucursal(sucursal)
                .usuario(persona)
                .caja(caja)
                .tipoPago(tipoPagoPrincipal)
                .estado("COMPLETADA")
                .totalMetros(cero)
                .nota(request.nota())
                .detalles(new ArrayList<>())
                .build();

        java.math.BigDecimal totalMetros = cero;
        double totalCompra = 0.0;
        String usuarioNombre = persona.getNombre() + (persona.getApellido() != null ? " " + persona.getApellido() : "");

        Map<Integer, java.math.BigDecimal> variacionPorProducto = new HashMap<>();
        for (RecepcionDetalleRequest dr : request.detalles()) {
            Producto producto = productoRepository.findById(dr.idProducto())
                    .orElseThrow(() -> new NotFoundException("Producto no encontrado con id: " + dr.idProducto()));
            variacionPorProducto.merge(producto.getIdProducto(), dr.metros(), java.math.BigDecimal::add);
        }
        for (Map.Entry<Integer, java.math.BigDecimal> entry : variacionPorProducto.entrySet()) {
            Producto producto = productoRepository.findById(entry.getKey()).orElseThrow();
            java.math.BigDecimal stock = producto.getStockActual() != null ? producto.getStockActual() : cero;
            if (stock.add(entry.getValue()).compareTo(cero) < 0) {
                throw new InvalidEntryException("La cantidad neta del material " + producto.getNombre() + " no puede dejar el stock negativo");
            }
        }

        for (RecepcionDetalleRequest dr : request.detalles()) {
            Producto producto = productoRepository.findById(dr.idProducto())
                    .orElseThrow(() -> new NotFoundException("Producto no encontrado con id: " + dr.idProducto()));
            if (dr.metros() == null || dr.metros().compareTo(cero) == 0) {
                throw new InvalidEntryException("La cantidad no puede ser cero para: " + producto.getNombre());
            }
            if (dr.precioCompra() == null || dr.precioCompra() < 0) {
                throw new InvalidEntryException("El precio de compra no puede ser negativo para: " + producto.getNombre());
            }

            java.math.BigDecimal precioCompraBd = java.math.BigDecimal.valueOf(dr.precioCompra());

            RecepcionDetalle detalle = RecepcionDetalle.builder()
                    .recepcion(recepcion)
                    .producto(producto)
                    .metros(dr.metros())
                    .precioCompra(dr.precioCompra())
                    .subtotal(precioCompraBd.multiply(dr.metros()).doubleValue())
                    .build();
            recepcion.getDetalles().add(detalle);
            totalCompra += detalle.getSubtotal();

            totalMetros = totalMetros.add(dr.metros());

            java.math.BigDecimal stockAnterior = producto.getStockActual() != null
                    ? producto.getStockActual() : cero;
            java.math.BigDecimal stockNuevo = stockAnterior.add(dr.metros())
                    .setScale(2, java.math.RoundingMode.HALF_UP);
            producto.setStockActual(stockNuevo);

            if (stockNuevo.compareTo(cero) > 0) {
                java.math.BigDecimal costoActual = producto.getCostoPromedio() != null
                        ? java.math.BigDecimal.valueOf(producto.getCostoPromedio()) : cero;
                java.math.BigDecimal costoNumerador = costoActual.multiply(stockAnterior)
                        .add(precioCompraBd.multiply(dr.metros()));
                double nuevoCosto = costoNumerador.divide(stockNuevo, 6,
                        java.math.RoundingMode.HALF_UP).doubleValue();
                producto.setCostoPromedio(nuevoCosto);
            }
            productoRepository.save(producto);

            InventarioSucursal inv = inventarioSucursalRepository
                    .findByProductoIdProductoAndSucursalIdSucursal(producto.getIdProducto(), sucursal.getIdSucursal())
                    .orElse(null);
            if (inv != null) {
                java.math.BigDecimal stockInv = inv.getStock() != null ? inv.getStock() : cero;
                inv.setStock(stockInv.add(dr.metros()).setScale(2, java.math.RoundingMode.HALF_UP));
                inventarioSucursalRepository.save(inv);
            }

            MovimientoStock ms = MovimientoStock.builder()
                    .producto(producto)
                    .sucursal(sucursal)
                    .tipoMovimiento(TipoMovimiento.RECEPCION)
                    .cantidad(dr.metros())
                    .stockAnterior(stockAnterior)
                    .stockNuevo(stockNuevo)
                    .referencia("Recepcion " + recepcion.getFolio())
                    .usuario(usuarioNombre)
                    .build();
            movimientoStockRepository.save(ms);
        }

        if (totalMetros.compareTo(cero) < 0) {
            throw new InvalidEntryException("La cantidad neta de la compra no puede ser negativa");
        }
        if (totalCompra < 0) {
            throw new InvalidEntryException("El importe neto de la compra no puede ser negativo");
        }
        if (request.pagos() != null && !request.pagos().isEmpty()) {
            double sumaPagos = pagos.stream().mapToDouble(VentaPagoRequest::monto).sum();
            if (Math.abs(sumaPagos - totalCompra) > 0.01) {
                throw new InvalidEntryException("La suma de los pagos debe ser igual al total de la compra");
            }
        } else {
            pagos = List.of(new VentaPagoRequest(request.idTipoPago(), totalCompra, null));
        }

        recepcion.setTotalMetros(totalMetros);
        recepcion = recepcionRepository.save(recepcion);
        finanzasService.registrarCompraPagos(recepcion.getIdRecepcion(), pagos,
                request.idSucursal(), recepcion.getFolio());

        if (caja != null) {
            for (VentaPagoRequest pago : pagos) {
                TipoPago tipoPago = tipoPagoRepository.findById(pago.idTipoPago())
                        .orElseThrow(() -> new NotFoundException("Tipo de pago no encontrado"));
                double montoPago = pago.monto();
                actualizarFondoPorPago(caja, tipoPago, -montoPago);
                if (tipoPago.getCuentaFinanciera() != null
                        && "EFECTIVO".equalsIgnoreCase(tipoPago.getCuentaFinanciera().getTipo())) {
                    if (caja.getSaldoActual() < montoPago) {
                    throw new InvalidEntryException("Saldo insuficiente en caja para registrar la compra");
                    }
                    movimientoCajaRepository.save(MovimientoCaja.builder()
                            .caja(caja).tipo(TipoMovimientoCaja.EGRESO).monto(montoPago)
                            .motivo("Compra " + recepcion.getFolio()).usuario(persona)
                            .fecha(LocalDateTime.now()).build());
                    caja.setSaldoActual(caja.getSaldoActual() - montoPago);
                    cajaRepository.save(caja);
                }
            }
        }

        auditoriaService.registrar("Recepcion", recepcion.getIdRecepcion(),
                "CREACION", persona.getUsuario(),
                "Recepcion " + recepcion.getFolio() + " - " + totalMetros + " m");

        return toResponse(recepcion, recepcionDetalleRepository.findByRecepcionIdRecepcion(recepcion.getIdRecepcion()));
    }

    @Override
    @Transactional
    public RecepcionResponse guardarEnEspera(RecepcionRequest request) {
        Sucursal sucursal = sucursalRepository.findById(request.idSucursal())
                .orElseThrow(() -> new NotFoundException("Sucursal no encontrada"));
        Caja caja = validarCaja(request.idCaja(), sucursal);
        Persona persona = obtenerPersonaActual();
        Proveedor proveedor = request.idProveedor() != null ? proveedorRepository.findById(request.idProveedor()).orElse(null) : null;
        TipoPago tipoPago = request.idTipoPago() != null ? tipoPagoRepository.findById(request.idTipoPago()).orElseThrow(() -> new NotFoundException("Tipo de pago no encontrado")) : null;
        Recepcion espera = Recepcion.builder().folio(generarFolio()).proveedor(proveedor).sucursal(sucursal)
                .usuario(persona).caja(caja).tipoPago(tipoPago).estado("ESPERA")
                .totalMetros(request.detalles().stream().map(RecepcionDetalleRequest::metros)
                        .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add))
                .nota(request.nota()).detalles(new ArrayList<>()).build();
        if (espera.getTotalMetros().compareTo(java.math.BigDecimal.ZERO) < 0)
            throw new InvalidEntryException("La cantidad neta no puede ser negativa");
        for (RecepcionDetalleRequest dr : request.detalles()) {
            Producto producto = productoRepository.findById(dr.idProducto()).orElseThrow(() -> new NotFoundException("Producto no encontrado"));
            if (dr.metros() == null || dr.metros().compareTo(java.math.BigDecimal.ZERO) == 0 || dr.precioCompra() == null || dr.precioCompra() < 0)
                throw new InvalidEntryException("Los conceptos deben tener cantidad distinta de cero y precio válido");
            espera.getDetalles().add(RecepcionDetalle.builder().recepcion(espera).producto(producto).metros(dr.metros())
                    .precioCompra(dr.precioCompra()).subtotal(dr.metros().multiply(java.math.BigDecimal.valueOf(dr.precioCompra())).doubleValue()).build());
        }
        return toResponse(recepcionRepository.save(espera), espera.getDetalles());
    }

    @Override
    @Transactional
    public RecepcionResponse actualizarEspera(Integer id, RecepcionRequest request) {
        Recepcion espera = buscarOExcepcion(id);
        if (!"ESPERA".equals(espera.getEstado())) throw new InvalidEntryException("La compra no está en espera");
        recepcionDetalleRepository.deleteAll(recepcionDetalleRepository.findByRecepcionIdRecepcion(id));
        espera.setNota(request.nota());
        if (request.idProveedor() != null) espera.setProveedor(proveedorRepository.findById(request.idProveedor()).orElse(null));
        if (request.idTipoPago() != null) espera.setTipoPago(tipoPagoRepository.findById(request.idTipoPago()).orElseThrow(() -> new NotFoundException("Tipo de pago no encontrado")));
        espera.setTotalMetros(request.detalles().stream().map(RecepcionDetalleRequest::metros).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        if (espera.getTotalMetros().compareTo(java.math.BigDecimal.ZERO) < 0)
            throw new InvalidEntryException("La cantidad neta no puede ser negativa");
        espera.getDetalles().clear();
        for (RecepcionDetalleRequest dr : request.detalles()) {
            Producto producto = productoRepository.findById(dr.idProducto()).orElseThrow(() -> new NotFoundException("Producto no encontrado"));
            espera.getDetalles().add(RecepcionDetalle.builder().recepcion(espera).producto(producto).metros(dr.metros())
                    .precioCompra(dr.precioCompra()).subtotal(dr.metros().multiply(java.math.BigDecimal.valueOf(dr.precioCompra())).doubleValue()).build());
        }
        return toResponse(recepcionRepository.save(espera), espera.getDetalles());
    }

    @Override
    @Transactional(readOnly = true)
    public RecepcionResponse reanudarEspera(Integer id) {
        Recepcion espera = buscarOExcepcion(id);
        if (!"ESPERA".equals(espera.getEstado())) throw new InvalidEntryException("La compra no está en espera");
        return toResponse(espera, recepcionDetalleRepository.findByRecepcionIdRecepcion(id));
    }

    @Override
    @Transactional
    public RecepcionResponse finalizarEspera(Integer id) {
        Recepcion espera = buscarOExcepcion(id);
        if (!"ESPERA".equals(espera.getEstado())) throw new InvalidEntryException("La compra no está en espera");
        if (espera.getTipoPago() == null) throw new InvalidEntryException("Selecciona el método de pago antes de finalizar la compra");
        RecepcionRequest request = new RecepcionRequest(espera.getSucursal().getIdSucursal(), espera.getCaja().getIdCaja(),
                espera.getProveedor() != null ? espera.getProveedor().getIdProveedor() : null, espera.getTipoPago().getIdTipoPago(), espera.getNota(),
                recepcionDetalleRepository.findByRecepcionIdRecepcion(id).stream().map(d -> new RecepcionDetalleRequest(d.getProducto().getIdProducto(), d.getMetros(), d.getPrecioCompra())).toList());
        RecepcionResponse result = crear(request);
        recepcionDetalleRepository.deleteAll(recepcionDetalleRepository.findByRecepcionIdRecepcion(id));
        recepcionRepository.delete(espera);
        return result;
    }

    @Override
    @Transactional
    public void cancelarEspera(Integer id) {
        Recepcion espera = buscarOExcepcion(id);
        if (!"ESPERA".equals(espera.getEstado())) throw new InvalidEntryException("La compra no está en espera");
        recepcionRepository.delete(espera);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecepcionResponse> listarEsperasPorCaja(Integer idCaja) {
        return recepcionRepository.findAll().stream().filter(r -> "ESPERA".equals(r.getEstado()) && r.getCaja() != null && r.getCaja().getIdCaja().equals(idCaja))
                .sorted(Comparator.comparing(Recepcion::getFechaRecepcion).reversed())
                .map(r -> toResponse(r, recepcionDetalleRepository.findByRecepcionIdRecepcion(r.getIdRecepcion()))).toList();
    }

    private Caja validarCaja(Integer idCaja, Sucursal sucursal) {
        if (idCaja == null) throw new InvalidEntryException("La compra debe estar asociada a una caja");
        Caja caja = cajaRepository.findById(idCaja).orElseThrow(() -> new NotFoundException("Caja no encontrada"));
        if (caja.getEstado() != CajaEstado.ABIERTA || !caja.getSucursal().getIdSucursal().equals(sucursal.getIdSucursal()))
            throw new InvalidEntryException("La caja seleccionada no está abierta o no pertenece a la sucursal");
        return caja;
    }

    private void actualizarFondoPorPago(Caja caja, TipoPago tipoPago, double variacion) {
        fondoCajaInicialRepository.findFirstByCajaIdCajaAndTipoPagoIdTipoPagoOrderByFechaAperturaDesc(
                        caja.getIdCaja(), tipoPago.getIdTipoPago()).ifPresent(fondo -> {
                    double saldo = fondo.getSaldoActual() != null ? fondo.getSaldoActual() : fondo.getMonto();
                    if (variacion < 0 && saldo + variacion < -0.001)
                        throw new InvalidEntryException("Saldo insuficiente en " + tipoPago.getNombre());
                    fondo.setSaldoActual(saldo + variacion);
                    fondoCajaInicialRepository.save(fondo);
                });
    }

    @Override
    @Transactional
    public void eliminar(Integer id) {
        Recepcion recepcion = buscarOExcepcion(id);
        Sucursal sucursal = recepcion.getSucursal();
        List<RecepcionDetalle> detalles = recepcionDetalleRepository.findByRecepcionIdRecepcion(id);

        finanzasService.eliminarCompra(id);
        if (recepcion.getCaja() != null && recepcion.getTipoPago() != null) {
            double montoCompra = detalles.stream().mapToDouble(d -> d.getSubtotal() != null ? d.getSubtotal() : 0.0).sum();
            actualizarFondoPorPago(recepcion.getCaja(), recepcion.getTipoPago(), montoCompra);
        }
        if (recepcion.getCaja() != null) {
            String motivo = "Compra " + recepcion.getFolio();
            movimientoCajaRepository.findByCajaIdCajaAndMotivo(recepcion.getCaja().getIdCaja(), motivo)
                    .stream().filter(m -> m.getTipo() == TipoMovimientoCaja.EGRESO).forEach(m -> {
                        double saldo = recepcion.getCaja().getSaldoActual() != null ? recepcion.getCaja().getSaldoActual() : 0.0;
                        recepcion.getCaja().setSaldoActual(saldo + m.getMonto());
                        movimientoCajaRepository.delete(m);
                    });
            cajaRepository.save(recepcion.getCaja());
        }

        for (RecepcionDetalle d : detalles) {
            Producto p = d.getProducto();
            java.math.BigDecimal stockP = p.getStockActual() != null
                    ? p.getStockActual() : java.math.BigDecimal.ZERO;
            java.math.BigDecimal stockRestadoP = stockP.subtract(d.getMetros());
            p.setStockActual(stockRestadoP.compareTo(java.math.BigDecimal.ZERO) < 0
                    ? java.math.BigDecimal.ZERO : stockRestadoP.setScale(2, java.math.RoundingMode.HALF_UP));
            productoRepository.save(p);
            InventarioSucursal inv = inventarioSucursalRepository
                    .findByProductoIdProductoAndSucursalIdSucursal(p.getIdProducto(), sucursal.getIdSucursal())
                    .orElse(null);
            if (inv != null) {
                java.math.BigDecimal stockInv = inv.getStock() != null
                        ? inv.getStock() : java.math.BigDecimal.ZERO;
                java.math.BigDecimal stockRestadoInv = stockInv.subtract(d.getMetros());
                inv.setStock(stockRestadoInv.compareTo(java.math.BigDecimal.ZERO) < 0
                        ? java.math.BigDecimal.ZERO : stockRestadoInv.setScale(2, java.math.RoundingMode.HALF_UP));
                inventarioSucursalRepository.save(inv);
            }
        }

        recepcionDetalleRepository.deleteAll(detalles);
        recepcionRepository.delete(recepcion);

        String usuario = SecurityContextHolder.getContext().getAuthentication().getName();
        auditoriaService.registrar("Recepcion", id, "ELIMINACION", usuario, "Recepcion " + recepcion.getFolio() + " eliminada");
    }

    @Override
    public Map<String, Object> stats() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRecepciones", recepcionRepository.count());
        result.put("totalMetros", recepcionRepository.sumTotalMetros());

        LocalDateTime desde = LocalDateTime.now().minusDays(30);
        List<Recepcion> recientes = recepcionRepository.buscar(null, null).stream()
                .filter(r -> r.getFechaRecepcion() != null && !r.getFechaRecepcion().isBefore(desde))
                .toList();
        result.put("recepciones30Dias", recientes.size());
        result.put("metros30Dias", recientes.stream()
                .map(r -> r.getTotalMetros() != null ? r.getTotalMetros() : java.math.BigDecimal.ZERO)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        return result;
    }

    private Recepcion buscarOExcepcion(Integer id) {
        return recepcionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Recepcion no encontrada con id: " + id));
    }

    private String generarFolio() {
        String prefix = "RE-";
        int num = 1;
        while (recepcionRepository.existsByFolio(prefix + String.format("%06d", num))) {
            num++;
        }
        return prefix + String.format("%06d", num);
    }

    private Persona obtenerPersonaActual() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return personaRepository.findByUsuario(username)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }

    private RecepcionResponse toResponse(Recepcion r, List<RecepcionDetalle> detalles) {
        List<RecepcionDetalleResponse> detalleResponses = detalles.stream()
                .map(d -> new RecepcionDetalleResponse(
                        d.getIdRecepcionDetalle(),
                        d.getProducto().getIdProducto(),
                        d.getProducto().getNombre(),
                        d.getProducto().getSku(),
                        d.getMetros(),
                        d.getPrecioCompra(), d.getSubtotal()))
                .toList();

        return new RecepcionResponse(
                r.getIdRecepcion(), r.getFolio(),
                r.getProveedor() != null ? r.getProveedor().getIdProveedor() : null,
                r.getProveedor() != null ? r.getProveedor().getNombre() : null,
                r.getProveedor() != null ? r.getProveedor().getRfc() : null,
                r.getSucursal().getIdSucursal(), r.getSucursal().getNombre(),
                r.getCaja() != null ? r.getCaja().getIdCaja() : null,
                r.getCaja() != null ? r.getCaja().getNombre() : null,
                r.getUsuario() != null ? r.getUsuario().getIdPersona() : null,
                r.getUsuario() != null ? r.getUsuario().getUsuario() : null,
                r.getTotalMetros(),
                 r.getNota(), r.getFechaRecepcion(), detalleResponses,
                 r.getTipoPago() != null ? r.getTipoPago().getIdTipoPago() : null,
                 r.getTipoPago() != null ? r.getTipoPago().getNombre() : null,
                 r.getEstado() != null ? r.getEstado() : "COMPLETADA");
    }
}
