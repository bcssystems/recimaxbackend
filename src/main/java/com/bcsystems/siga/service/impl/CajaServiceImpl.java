package com.bcsystems.siga.service.impl;

import com.bcsystems.siga.domain.*;
import com.bcsystems.siga.domain.en.*;
import com.bcsystems.siga.dto.*;
import com.bcsystems.siga.exception.InvalidEntryException;
import com.bcsystems.siga.exception.NotFoundException;
import com.bcsystems.siga.repository.*;
import com.bcsystems.siga.service.AuditoriaService;
import com.bcsystems.siga.service.CajaService;
import com.bcsystems.siga.service.ConfiguracionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CajaServiceImpl implements CajaService {

    private final CajaRepository cajaRepository;
    private final SucursalRepository sucursalRepository;
    private final CorteCajaRepository corteCajaRepository;
    private final MovimientoCajaRepository movimientoCajaRepository;
    private final VentaRepository ventaRepository;
    private final PersonaRepository personaRepository;
    private final AuditoriaService auditoriaService;
    private final VentaPagoRepository ventaPagoRepository;
    private final CorteDetallePagoRepository corteDetallePagoRepository;
    private final com.bcsystems.siga.service.FinanzasService finanzasService;
    private final TipoPagoRepository tipoPagoRepository;
    private final GastoRepository gastoRepository;
    private final AbonoRepository abonoRepository;
    private final AbonoPagoRepository abonoPagoRepository;
    private final ConfiguracionService configuracionService;
    private final RecepcionDetalleRepository recepcionDetalleRepository;
    private final FondoCajaInicialRepository fondoCajaInicialRepository;
    private final RecepcionRepository recepcionRepository;

    @Override
    public List<CajaResponse> listar() {
        return cajaRepository.findByActivaTrueOrderByNombre().stream()
                .map(this::toResponse).toList();
    }

    @Override
    public List<CajaResponse> listarPorSucursal(Integer idSucursal) {
        return cajaRepository.findBySucursalIdSucursalAndActivaTrue(idSucursal).stream()
                .map(this::toResponse).toList();
    }

    @Override
    public CajaResponse obtenerPorId(Integer id) {
        return toResponse(buscarOExcepcion(id));
    }

    @Override
    public double obtenerSaldoInicialSugerido(Integer id) {
        buscarOExcepcion(id);
        return configuracionService.getValorDouble("fondoCajas", 0.0);
    }

    @Override
    @Transactional
    public CajaResponse crear(CajaRequest request) {
        Sucursal sucursal = sucursalRepository.findById(request.idSucursal())
                .orElseThrow(() -> new NotFoundException("Sucursal no encontrada"));

        TipoCaja tipo = request.tipo() != null ? TipoCaja.valueOf(request.tipo()) : TipoCaja.NORMAL;
        validarCajaUnica(sucursal, tipo, null);

        Caja caja = Caja.builder()
                .nombre(request.nombre())
                .tipo(tipo)
                .sucursal(sucursal)
                .estado(CajaEstado.CERRADA)
                .saldoActual(0.0)
                .activa(true)
                .build();
        caja = cajaRepository.save(caja);

        String usuario = obtenerUsuarioActual();
        auditoriaService.registrar("Caja", caja.getIdCaja(), AccionAuditoria.CREACION.name(),
                usuario, "Caja creada: " + caja.getNombre());

        return toResponse(caja);
    }

    @Override
    @Transactional
    public CajaResponse actualizar(Integer id, CajaRequest request) {
        Caja caja = buscarOExcepcion(id);
        Sucursal sucursal = sucursalRepository.findById(request.idSucursal())
                .orElseThrow(() -> new NotFoundException("Sucursal no encontrada"));
        TipoCaja tipo = request.tipo() != null ? TipoCaja.valueOf(request.tipo()) : TipoCaja.NORMAL;
        validarCajaUnica(sucursal, tipo, id);
        caja.setNombre(request.nombre());
        caja.setSucursal(sucursal);
        caja.setTipo(tipo);
        caja = cajaRepository.save(caja);

        String usuario = obtenerUsuarioActual();
        auditoriaService.registrar("Caja", id, AccionAuditoria.ACTUALIZACION.name(),
                usuario, "Caja actualizada: " + caja.getNombre());

        return toResponse(caja);
    }

    @Override
    @Transactional
    public void eliminar(Integer id) {
        Caja caja = buscarOExcepcion(id);
        caja.setActiva(false);
        cajaRepository.save(caja);
    }

    @Override
    @Transactional
    public CajaResponse abrirCaja(Integer id, AperturaCajaRequest request) {
        Caja caja = buscarOExcepcion(id);
        if (caja.getEstado() == CajaEstado.ABIERTA) {
            throw new InvalidEntryException("La caja ya está abierta");
        }
        if (request.saldoInicial() < 0) {
            throw new InvalidEntryException("El saldo inicial no puede ser negativo");
        }
        LocalDateTime fechaApertura = LocalDateTime.now();
        caja.setEstado(CajaEstado.ABIERTA);
        caja.setSaldoActual(request.saldoInicial());
        caja.setFechaApertura(fechaApertura);
        caja.setFechaCierre(null);
        caja = cajaRepository.save(caja);

        List<FondoInicialCajaRequest> fondos = request.fondos() == null ? List.of() : request.fondos();
        if (fondos.isEmpty()) {
            TipoPago efectivo = tipoPagoRepository.findByActivoTrueOrderByNombreAsc().stream()
                    .filter(t -> t.getNombre() != null && t.getNombre().toUpperCase().contains("EFECTIVO"))
                    .findFirst().orElse(null);
            if (efectivo != null) fondos = List.of(new FondoInicialCajaRequest(efectivo.getIdTipoPago(), request.saldoInicial()));
        }
        for (FondoInicialCajaRequest fondo : fondos) {
            if (fondo == null || fondo.idTipoPago() == null || fondo.monto() == null || fondo.monto() < 0)
                throw new InvalidEntryException("Los fondos iniciales deben tener método y monto válido");
            TipoPago tipoPago = tipoPagoRepository.findById(fondo.idTipoPago())
                    .orElseThrow(() -> new NotFoundException("Tipo de pago no encontrado"));
            fondoCajaInicialRepository.save(FondoCajaInicial.builder().caja(caja).tipoPago(tipoPago)
                    .monto(fondo.monto()).saldoActual(fondo.monto()).fechaApertura(fechaApertura).build());
        }

        String usuario = obtenerUsuarioActual();
        auditoriaService.registrar("Caja", id, AccionAuditoria.CREACION.name(),
                usuario, "Caja abierta con saldo inicial: $" + request.saldoInicial());

        return toResponse(caja);
    }

    @Override
    @Transactional
    public CajaResponse cerrarCaja(Integer id) {
        Caja caja = buscarOExcepcion(id);
        if (caja.getEstado() == CajaEstado.CERRADA) {
            throw new InvalidEntryException("La caja ya está cerrada");
        }
        realizarCorte(id);
        return toResponse(buscarOExcepcion(id));
    }

    @Override
    @Transactional
    public CajaResponse ingresarEfectivo(Integer id, MovimientoCajaRequest request) {
        Caja caja = buscarOExcepcion(id);
        validarCajaAbierta(caja);

        MovimientoCaja mov = MovimientoCaja.builder()
                .caja(caja)
                .tipo(TipoMovimientoCaja.INGRESO)
                .monto(request.monto())
                .motivo(request.motivo())
                .usuario(obtenerPersonaActual())
                .fecha(LocalDateTime.now())
                .build();
        movimientoCajaRepository.save(mov);

        caja.setSaldoActual(caja.getSaldoActual() + request.monto());
        actualizarFondoEfectivo(caja, request.monto());
        caja = cajaRepository.save(caja);

        return toResponse(caja);
    }

    @Override
    @Transactional
    public CajaResponse retirarEfectivo(Integer id, MovimientoCajaRequest request) {
        Caja caja = buscarOExcepcion(id);
        validarCajaAbierta(caja);

        if (caja.getSaldoActual() < request.monto()) {
            throw new InvalidEntryException("Saldo insuficiente en caja");
        }

        MovimientoCaja mov = MovimientoCaja.builder()
                .caja(caja)
                .tipo(TipoMovimientoCaja.EGRESO)
                .monto(request.monto())
                .motivo(request.motivo())
                .usuario(obtenerPersonaActual())
                .fecha(LocalDateTime.now())
                .build();
        movimientoCajaRepository.save(mov);

        caja.setSaldoActual(caja.getSaldoActual() - request.monto());
        actualizarFondoEfectivo(caja, -request.monto());
        caja = cajaRepository.save(caja);

        return toResponse(caja);
    }

    @Override
    public List<MovimientoCajaResponse> movimientos(Integer id) {
        return movimientoCajaRepository.findByCajaIdCajaOrderByFechaDesc(id).stream()
                .map(m -> new MovimientoCajaResponse(
                        m.getIdMovimientoCaja(), m.getCaja().getIdCaja(),
                        m.getCaja().getNombre(), m.getTipo().name(),
                        m.getMonto(), m.getMotivo(), m.getUsuario().getUsuario(), m.getFecha()))
                .toList();
    }

    @Override
    public CorteResponse previewCorte(Integer id) {
        Caja caja = buscarOExcepcion(id);
        LocalDateTime apertura = caja.getFechaApertura();
        LocalDateTime ahora = LocalDateTime.now();

        List<Venta> ventas = ventaRepository
                .findByCajaIdCajaAndFechaBetweenOrderByFechaDesc(id, apertura, ahora);
        List<MovimientoCaja> movs = movimientoCajaRepository
                .findByCajaIdCajaAndFechaBetweenOrderByFechaDesc(id, apertura, ahora);

        double totalVentas = ventas.stream()
                .filter(v -> v.getEstado() == EstadoVenta.COMPLETADA)
                .mapToDouble(Venta::getTotal).sum();
        double totalCompras = Optional.ofNullable(recepcionDetalleRepository
                .sumarComprasPorCajaYFecha(id, apertura, ahora)).orElse(0.0);
        double totalContado = ventas.stream()
                .filter(v -> v.getEstado() == EstadoVenta.COMPLETADA && v.getTipoVenta() == TipoVenta.CONTADO)
                .mapToDouble(Venta::getTotal).sum();
        double totalCredito = ventas.stream()
                .filter(v -> v.getEstado() == EstadoVenta.COMPLETADA && v.getTipoVenta() == TipoVenta.CREDITO)
                .mapToDouble(Venta::getTotal).sum();
        double totalIngresos = movs.stream()
                .filter(m -> m.getTipo() == TipoMovimientoCaja.INGRESO)
                .mapToDouble(MovimientoCaja::getMonto).sum();
        double totalEgresos = movs.stream()
                .filter(m -> m.getTipo() == TipoMovimientoCaja.EGRESO)
                .mapToDouble(MovimientoCaja::getMonto).sum();

        List<Gasto> gastosPeriodo = gastoRepository
                .findByCajaIdCajaAndFechaAutorizacionBetweenOrderByFechaAutorizacionAsc(id, apertura, ahora);
        double totalGastos = gastosPeriodo.stream()
                .mapToDouble(Gasto::getMonto).sum();

        List<VentaPago> pagosEnRango = ventaPagoRepository.findByCajaAndFechaRange(id, apertura, ahora);
        List<Abono> abonosEnRango = abonoRepository
                .findByCajaIdCajaAndFechaBetweenOrderByFechaDesc(id, apertura, ahora);
        double totalAbonos = abonosEnRango.stream().mapToDouble(Abono::getMonto).sum();
        double ventasEfectivo = pagosEnRango.stream().filter(p -> esEfectivo(p.getTipoPago()))
                .mapToDouble(VentaPago::getMonto).sum();
        double abonosEfectivo = 0.0;
        for (Abono abono : abonosEnRango) {
            List<AbonoPago> pagosAbono = abonoPagoRepository.findByAbonoIdAbono(abono.getIdAbono());
            if (!pagosAbono.isEmpty()) abonosEfectivo += pagosAbono.stream()
                    .filter(p -> esEfectivo(p.getTipoPago())).mapToDouble(AbonoPago::getMonto).sum();
            else if (esEfectivo(abono.getTipoPago())) abonosEfectivo += abono.getMonto();
        }
        double saldoInicial = caja.getSaldoActual() - totalIngresos + totalEgresos + totalGastos - ventasEfectivo - abonosEfectivo;
        double saldoEsperado = saldoInicial + ventasEfectivo + abonosEfectivo + totalIngresos - totalEgresos - totalGastos;
        List<Recepcion> comprasEnRango = recepcionRepository
                .findByCajaIdCajaAndFechaRecepcionBetweenAndEstadoOrderByFechaRecepcionDesc(id, apertura, ahora, "COMPLETADA");

        java.util.Map<Integer, TipoPago> tipoPorId = pagosEnRango.stream()
                .map(VentaPago::getTipoPago)
                .collect(java.util.stream.Collectors.toMap(
                        TipoPago::getIdTipoPago, tp -> tp,
                        (a, b) -> a, java.util.LinkedHashMap::new));
        java.util.Map<Integer, Double> montosPorTipo = new java.util.HashMap<>(
                pagosEnRango.stream().collect(java.util.stream.Collectors.groupingBy(
                        vp -> vp.getTipoPago().getIdTipoPago(),
                        java.util.stream.Collectors.summingDouble(VentaPago::getMonto))));

        for (Abono a : abonosEnRango) {
            List<AbonoPago> pagosAbono = abonoPagoRepository.findByAbonoIdAbono(a.getIdAbono());
            if (!pagosAbono.isEmpty()) {
                for (AbonoPago ap : pagosAbono) {
                    Integer idTipo = ap.getTipoPago().getIdTipoPago();
                    montosPorTipo.merge(idTipo, ap.getMonto(), Double::sum);
                    tipoPorId.putIfAbsent(idTipo, ap.getTipoPago());
                }
            } else if (a.getTipoPago() != null) {
                Integer idTipo = a.getTipoPago().getIdTipoPago();
                montosPorTipo.merge(idTipo, a.getMonto(), Double::sum);
                tipoPorId.putIfAbsent(idTipo, a.getTipoPago());
            }
        }
        for (Recepcion compra : comprasEnRango) {
            if (compra.getTipoPago() == null) continue;
            double monto = recepcionDetalleRepository.findByRecepcionIdRecepcion(compra.getIdRecepcion()).stream()
                    .mapToDouble(d -> d.getSubtotal() != null ? d.getSubtotal() : 0.0).sum();
            Integer idTipo = compra.getTipoPago().getIdTipoPago();
            montosPorTipo.merge(idTipo, -monto, Double::sum);
            tipoPorId.putIfAbsent(idTipo, compra.getTipoPago());
        }
        List<FondoInicialCajaResponse> fondosIniciales = obtenerFondosIniciales(id, apertura, ahora);
        for (FondoInicialCajaResponse fondo : fondosIniciales) {
            montosPorTipo.merge(fondo.idTipoPago(), fondo.monto(), Double::sum);
            tipoPagoRepository.findById(fondo.idTipoPago()).ifPresent(tp -> tipoPorId.putIfAbsent(fondo.idTipoPago(), tp));
        }

        List<CorteDetallePagoDto> detallePagos = montosPorTipo.entrySet().stream()
                .map(e -> new CorteDetallePagoDto(
                        e.getKey(), tipoPorId.get(e.getKey()).getNombre(), e.getValue(), null))
                .toList();
        double totalReal = 0.0;
        double diferencia = 0.0;

        List<AbonoCorteDto> abonosList = abonosEnRango.stream()
                .map(a -> new AbonoCorteDto(
                        a.getIdAbono(),
                        a.getCredito() != null ? a.getCredito().getIdCredito() : null,
                        a.getCredito() != null ? a.getCredito().getFolio() : null,
                        a.getCredito() != null && a.getCredito().getCliente() != null
                                ? a.getCredito().getCliente().getIdCliente() : null,
                        a.getCredito() != null && a.getCredito().getCliente() != null
                                ? a.getCredito().getCliente().getNombre() + " "
                                  + a.getCredito().getCliente().getApellidoPaterno() : null,
                        a.getFecha(),
                        a.getTipoPago() != null ? a.getTipoPago().getNombre() : a.getTipo().name(),
                        a.getMonto(),
                        abonoPagoRepository.findByAbonoIdAbono(a.getIdAbono()).stream()
                                .map(ap -> new AbonoPagoResponse(
                                        ap.getIdAbonoPago(),
                                        ap.getTipoPago().getIdTipoPago(),
                                        ap.getTipoPago().getNombre(),
                                        ap.getMonto(),
                                        ap.getReferencia()))
                                .toList()))
                .toList();

        return new CorteResponse(null, id, caja.getNombre(),
                caja.getSucursal().getIdSucursal(), caja.getSucursal().getNombre(),
                saldoInicial,
                totalVentas, totalCompras, totalContado, totalCredito,
                totalIngresos, totalEgresos, totalGastos, totalAbonos, caja.getSaldoActual(),
                saldoEsperado,
                apertura, ahora, obtenerUsuarioActual(), detallePagos, fondosIniciales,
                gastosPeriodo.stream().map(this::toGastoResponse).toList(),
                totalReal, diferencia, abonosList);
    }

    @Override
    @Transactional
    public CorteResponse realizarCorte(Integer id) {
        Caja caja = buscarOExcepcion(id);
        validarCajaAbierta(caja);

        CorteResponse preview = previewCorte(id);
        String usuario = obtenerUsuarioActual();

        CorteCaja corte = CorteCaja.builder()
                .caja(caja)
                .saldoInicial(preview.saldoInicial())
                .totalVentas(preview.totalVentas())
                .totalVentasContado(preview.totalVentasContado())
                .totalVentasCredito(preview.totalVentasCredito())
                .totalIngresos(preview.totalIngresos())
                .totalEgresos(preview.totalEgresos())
                .totalAbonos(preview.totalAbonos())
                .saldoFinalContado(preview.saldoFinalContado())
                .fechaApertura(preview.fechaApertura())
                .fechaCierre(LocalDateTime.now())
                .usuario(obtenerPersonaActual())
                .build();
        corteCajaRepository.save(corte);

        finanzasService.registrarCorte(corte);

        caja.setEstado(CajaEstado.CERRADA);
        caja.setFechaCierre(LocalDateTime.now());
        cajaRepository.save(caja);

        if (preview.detallePagos() != null) {
            for (CorteDetallePagoDto dto : preview.detallePagos()) {
                TipoPago tp = tipoPagoRepository.findById(dto.idTipoPago())
                        .orElse(null);
                if (tp != null) {
                    CorteDetallePago det = CorteDetallePago.builder()
                            .corte(corte)
                            .tipoPago(tp)
                            .monto(dto.monto())
                            .build();
                    corteDetallePagoRepository.save(det);
                }
            }
        }

        auditoriaService.registrar("CorteCaja", corte.getIdCorte(), AccionAuditoria.CREACION.name(),
                usuario, "Corte realizado - Total ventas: $" + preview.totalVentas());

        return new CorteResponse(
                corte.getIdCorte(), id, caja.getNombre(),
                caja.getSucursal().getIdSucursal(), caja.getSucursal().getNombre(),
                 preview.saldoInicial(), preview.totalVentas(), preview.totalCompras(),
                 preview.totalVentasContado(), preview.totalVentasCredito(),
                preview.totalIngresos(), preview.totalEgresos(), preview.totalGastos(),
                preview.totalAbonos(),
                preview.saldoFinalContado(), preview.saldoEsperado(),
                 preview.fechaApertura(),
                 corte.getFechaCierre(), usuario, preview.detallePagos(), preview.fondosIniciales(),
                preview.gastos(),
                preview.totalReal(), preview.diferencia(),
                preview.abonos());
    }

    @Override
    @Transactional
    public CorteResponse actualizarDetallePagos(Integer idCorte,
                                                  List<CorteDetallePagoUpdateRequest.ItemDetallePago> pagos) {
        Persona persona = obtenerPersonaActual();

        CorteCaja corte = corteCajaRepository.findById(idCorte)
                .orElseThrow(() -> new NotFoundException("Corte no encontrado con id: " + idCorte));

        List<CorteDetallePago> detalles = corteDetallePagoRepository.findByCorteIdCorte(idCorte);

        for (CorteDetallePagoUpdateRequest.ItemDetallePago item : pagos) {
            detalles.stream()
                    .filter(d -> d.getTipoPago().getIdTipoPago().equals(item.idTipoPago()))
                    .findFirst()
                    .ifPresent(d -> d.setMontoReal(item.montoReal()));
        }
        corteDetallePagoRepository.saveAll(detalles);

        auditoriaService.registrar("CorteCaja", idCorte, AccionAuditoria.ACTUALIZACION.name(),
                persona.getUsuario(), "Conteos reales actualizados en corte #" + idCorte);

        return toResponseCorte(corte);
    }

    private CorteResponse toResponseCorte(CorteCaja corte) {
        List<CorteDetallePago> detalles = corteDetallePagoRepository.findByCorteIdCorte(corte.getIdCorte());
        List<CorteDetallePagoDto> detallePagos = detalles.stream()
                .map(d -> new CorteDetallePagoDto(
                        d.getTipoPago().getIdTipoPago(),
                        d.getTipoPago().getNombre(),
                        d.getMonto(),
                        d.getMontoReal()))
                .toList();
        double totalReal = detallePagos.stream()
                .filter(d -> d.montoReal() != null)
                .mapToDouble(CorteDetallePagoDto::montoReal)
                .sum();
        double sistema = detallePagos.stream().mapToDouble(CorteDetallePagoDto::monto).sum();
        double diferencia = totalReal > 0 ? totalReal - sistema : 0.0;

        List<AbonoCorteDto> abonosList = (corte.getCaja() != null && corte.getFechaApertura() != null
                && corte.getFechaCierre() != null)
                ? abonoRepository
                        .findByCajaIdCajaAndFechaBetweenOrderByFechaDesc(corte.getCaja().getIdCaja(),
                                corte.getFechaApertura(), corte.getFechaCierre())
                        .stream().map(this::toAbonoCorteDto).toList()
                : java.util.List.of();

        return new CorteResponse(
                corte.getIdCorte(), corte.getCaja().getIdCaja(), corte.getCaja().getNombre(),
                corte.getCaja().getSucursal().getIdSucursal(), corte.getCaja().getSucursal().getNombre(),
                 corte.getSaldoInicial(), corte.getTotalVentas(),
                 Optional.ofNullable(recepcionDetalleRepository.sumarComprasPorCajaYFecha(
                         corte.getCaja().getIdCaja(), corte.getFechaApertura(), corte.getFechaCierre())).orElse(0.0),
                 corte.getTotalVentasContado(), corte.getTotalVentasCredito(),
                corte.getTotalIngresos(), corte.getTotalEgresos(), 0.0,
                corte.getTotalAbonos() != null ? corte.getTotalAbonos() : 0.0,
                corte.getSaldoFinalContado(), null,
                 corte.getFechaApertura(), corte.getFechaCierre(),
                 corte.getUsuario().getUsuario(), detallePagos,
                 obtenerFondosIniciales(corte.getCaja().getIdCaja(), corte.getFechaApertura(), corte.getFechaCierre()),
                java.util.List.of(),
                totalReal > 0 ? totalReal : null,
                totalReal > 0 ? diferencia : null,
                abonosList);
    }

    private List<FondoInicialCajaResponse> obtenerFondosIniciales(Integer idCaja, LocalDateTime inicio, LocalDateTime fin) {
        if (inicio == null || fin == null) return List.of();
        return fondoCajaInicialRepository.findByCajaIdCajaAndFechaAperturaBetween(
                        idCaja, inicio.minusSeconds(2), fin.plusSeconds(2)).stream()
                .map(f -> new FondoInicialCajaResponse(f.getTipoPago().getIdTipoPago(), f.getTipoPago().getNombre(), f.getMonto(), f.getSaldoActual()))
                .toList();
    }

    private boolean esEfectivo(TipoPago tipoPago) {
        return tipoPago != null && tipoPago.getNombre() != null
                && tipoPago.getNombre().toUpperCase().contains("EFECTIVO");
    }

    private void actualizarFondoEfectivo(Caja caja, double variacion) {
        tipoPagoRepository.findByActivoTrueOrderByNombreAsc().stream()
                .filter(this::esEfectivo).findFirst()
                .flatMap(tp -> fondoCajaInicialRepository.findFirstByCajaIdCajaAndTipoPagoIdTipoPagoOrderByFechaAperturaDesc(caja.getIdCaja(), tp.getIdTipoPago()))
                .ifPresent(f -> {
                    f.setSaldoActual((f.getSaldoActual() != null ? f.getSaldoActual() : f.getMonto()) + variacion);
                    fondoCajaInicialRepository.save(f);
                });
    }

    private AbonoCorteDto toAbonoCorteDto(Abono a) {
        String cliente = null;
        Integer idCredito = null;
        Integer idCliente = null;
        String folio = null;
        if (a.getCredito() != null) {
            idCredito = a.getCredito().getIdCredito();
            folio = a.getCredito().getFolio();
            if (a.getCredito().getCliente() != null) {
                idCliente = a.getCredito().getCliente().getIdCliente();
                cliente = a.getCredito().getCliente().getNombre() + " "
                        + a.getCredito().getCliente().getApellidoPaterno();
            }
        }
        return new AbonoCorteDto(
                a.getIdAbono(), idCredito, folio, idCliente, cliente,
                a.getFecha(),
                a.getTipoPago() != null ? a.getTipoPago().getNombre() : a.getTipo().name(),
                a.getMonto(),
                abonoPagoRepository.findByAbonoIdAbono(a.getIdAbono()).stream()
                        .map(ap -> new AbonoPagoResponse(
                                ap.getIdAbonoPago(),
                                ap.getTipoPago().getIdTipoPago(),
                                ap.getTipoPago().getNombre(),
                                ap.getMonto(),
                                ap.getReferencia()))
                        .toList());
    }

    private GastoResponse toGastoResponse(Gasto g) {
        return new GastoResponse(
                g.getIdGasto(), g.getCaja().getIdCaja(),
                g.getCaja().getNombre(),
                g.getCaja().getSucursal() != null ? g.getCaja().getSucursal().getNombre() : null,
                g.getDescripcion(),
                g.getMonto(), g.getUsuario().getUsuario(),
                g.getAutorizador() != null ? g.getAutorizador().getUsuario() : null,
                g.getEstado().name(), g.getFechaCreacion(),
                g.getFechaAutorizacion());
    }

    private Caja buscarOExcepcion(Integer id) {
        return cajaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Caja no encontrada con id: " + id));
    }

    private void validarCajaAbierta(Caja caja) {
        if (caja.getEstado() != CajaEstado.ABIERTA) {
            throw new InvalidEntryException("La caja debe estar abierta para realizar esta operación");
        }
    }

    private void validarCajaUnica(Sucursal sucursal, TipoCaja tipo, Integer idExcluir) {
        boolean existe = cajaRepository.findBySucursalIdSucursalAndActivaTrue(sucursal.getIdSucursal()).stream()
                .anyMatch(c -> c.getTipo() == tipo
                        && (idExcluir == null || !c.getIdCaja().equals(idExcluir)));
        if (existe) {
            throw new InvalidEntryException("Ya existe una caja " + tipo.name().toLowerCase()
                    + " activa en la sucursal " + sucursal.getNombre());
        }
    }

    private String obtenerUsuarioActual() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private Persona obtenerPersonaActual() {
        String username = obtenerUsuarioActual();
        return personaRepository.findByUsuario(username)
                .orElseThrow(() -> new NotFoundException("Usuario no encontrado"));
    }

    private CajaResponse toResponse(Caja caja) {
        return new CajaResponse(
                caja.getIdCaja(), caja.getNombre(),
                caja.getTipo() != null ? caja.getTipo().name() : "NORMAL",
                caja.getSucursal().getIdSucursal(),
                caja.getSucursal().getNombre(),
                caja.getEstado().name(),
                caja.getSaldoActual(),
                caja.getFechaApertura(),
                caja.getFechaCierre(),
                caja.getActiva());
    }
}
