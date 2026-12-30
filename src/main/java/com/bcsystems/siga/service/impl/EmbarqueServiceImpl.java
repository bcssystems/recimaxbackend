package com.bcsystems.siga.service.impl;

import com.bcsystems.siga.domain.*;
import com.bcsystems.siga.domain.en.*;
import com.bcsystems.siga.dto.*;
import com.bcsystems.siga.exception.*;
import com.bcsystems.siga.repository.*;
import com.bcsystems.siga.service.*;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class EmbarqueServiceImpl implements EmbarqueService {
    private final EmbarqueRepository embarques; private final VehiculoRepository vehiculos; private final SucursalRepository sucursales;
    private final PersonaRepository personas; private final ClienteRepository clientes; private final ProductoRepository productos; private final InventarioSucursalRepository inventarios;
    private final MovimientoStockRepository movimientos; private final AuditoriaService auditoria;
    public EmbarqueServiceImpl(EmbarqueRepository embarques, VehiculoRepository vehiculos, SucursalRepository sucursales, PersonaRepository personas,
                               ClienteRepository clientes, ProductoRepository productos, InventarioSucursalRepository inventarios, MovimientoStockRepository movimientos, AuditoriaService auditoria) {
        this.embarques=embarques; this.vehiculos=vehiculos; this.sucursales=sucursales; this.personas=personas; this.clientes=clientes; this.productos=productos; this.inventarios=inventarios; this.movimientos=movimientos; this.auditoria=auditoria;
    }
    @Override public Page<EmbarqueResponse> listar(EstadoEmbarque estado, Pageable pageable) { return (estado == null ? embarques.findAll(pageable) : embarques.findByEstado(estado, pageable)).map(this::response); }
    @Override @Transactional(readOnly=true) public EmbarqueResponse obtener(Integer id) { return response(buscar(id)); }
    @Override @Transactional public EmbarqueResponse crear(EmbarqueRequest r) {
        Sucursal s=sucursales.findById(r.idSucursal()).orElseThrow(() -> new NotFoundException("Sucursal no encontrada"));
        Vehiculo v=vehiculos.findById(r.idVehiculo()).orElseThrow(() -> new NotFoundException("Vehículo no encontrado"));
        if (!Boolean.TRUE.equals(v.getActivo())) throw new InvalidEntryException("El vehículo está inactivo");
        Persona p=personas.findById(r.idConductor()).orElseThrow(() -> new NotFoundException("Usuario/conductor no encontrado"));
        if (!Boolean.TRUE.equals(p.getActiva())) throw new InvalidEntryException("El usuario/conductor está inactivo");
        Cliente c=r.idCliente()==null?null:clientes.findById(r.idCliente()).orElseThrow(() -> new NotFoundException("Cliente no encontrado"));
        if (r.tipoEmbarque()==TipoEmbarque.VENTA && c==null) throw new InvalidEntryException("El cliente es obligatorio para embarques de venta");
        Embarque e=Embarque.builder().folio(generarFolio()).sucursal(s).vehiculo(v).conductor(p).cliente(c).tipoEmbarque(r.tipoEmbarque()==null?TipoEmbarque.VENTA:r.tipoEmbarque()).fechaProgramada(r.fechaProgramada()).destino(r.destino()).observaciones(r.observaciones()).usuarioCreacion(usuario()).estado(r.fechaProgramada()==null?EstadoEmbarque.BORRADOR:EstadoEmbarque.PROGRAMADO).build();
        BigDecimal peso=BigDecimal.ZERO, importe=BigDecimal.ZERO;
        for (EmbarqueRequest.Detalle d:r.detalles()) {
            Producto prod=productos.findById(d.idProducto()).orElseThrow(() -> new NotFoundException("Producto no encontrado: "+d.idProducto()));
            EmbarqueDetalle ed=EmbarqueDetalle.builder().embarque(e).producto(prod).cantidad(d.cantidad()).pesoLocal(d.pesoLocal()).importeEsperado(d.importeEsperado()).build(); e.getDetalles().add(ed); peso=peso.add(d.pesoLocal()); importe=importe.add(d.importeEsperado());
        }
        if (v.getCapacidadKg()!=null && peso.compareTo(v.getCapacidadKg())>0) throw new InvalidEntryException("El peso excede la capacidad del vehículo");
        e.setPesoLocalTotal(peso); e.setImporteEsperado(importe); e.setMermaPeso(BigDecimal.ZERO); e.setDiferenciaImporte(BigDecimal.ZERO); e=embarques.save(e);
        auditoria.registrar("EMBARQUE",e.getIdEmbarque(),AccionAuditoria.CREACION.name(),usuario(),"Se creó el embarque "+e.getFolio()); return response(e);
    }
    @Override @Transactional public EmbarqueResponse actualizar(Integer id, EmbarqueRequest r) {
        Embarque e=buscar(id); if(e.getEstado()!=EstadoEmbarque.BORRADOR) throw new InvalidEntryException("Solo se pueden editar embarques en borrador");
        Sucursal s=sucursales.findById(r.idSucursal()).orElseThrow(() -> new NotFoundException("Sucursal no encontrada"));
        Vehiculo v=vehiculos.findById(r.idVehiculo()).orElseThrow(() -> new NotFoundException("Vehículo no encontrado"));
        Persona p=personas.findById(r.idConductor()).orElseThrow(() -> new NotFoundException("Usuario/conductor no encontrado"));
        if(!Boolean.TRUE.equals(v.getActivo()) || !Boolean.TRUE.equals(p.getActiva())) throw new InvalidEntryException("El vehículo y el conductor deben estar activos");
        Cliente c=r.idCliente()==null?null:clientes.findById(r.idCliente()).orElseThrow(() -> new NotFoundException("Cliente no encontrado")); if(r.tipoEmbarque()==TipoEmbarque.VENTA&&c==null)throw new InvalidEntryException("El cliente es obligatorio para embarques de venta");
        BigDecimal peso=BigDecimal.ZERO, importe=BigDecimal.ZERO; e.getDetalles().clear(); e.setSucursal(s); e.setVehiculo(v); e.setConductor(p); e.setCliente(c); e.setTipoEmbarque(r.tipoEmbarque()==null?e.getTipoEmbarque():r.tipoEmbarque()); e.setFechaProgramada(r.fechaProgramada()); e.setDestino(r.destino()); e.setObservaciones(r.observaciones());
        for(EmbarqueRequest.Detalle d:r.detalles()){Producto prod=productos.findById(d.idProducto()).orElseThrow(() -> new NotFoundException("Producto no encontrado: "+d.idProducto())); e.getDetalles().add(EmbarqueDetalle.builder().embarque(e).producto(prod).cantidad(d.cantidad()).pesoLocal(d.pesoLocal()).importeEsperado(d.importeEsperado()).build()); peso=peso.add(d.pesoLocal()); importe=importe.add(d.importeEsperado());}
        if(v.getCapacidadKg()!=null && peso.compareTo(v.getCapacidadKg())>0) throw new InvalidEntryException("El peso excede la capacidad del vehículo"); e.setPesoLocalTotal(peso); e.setImporteEsperado(importe); embarques.save(e); auditoria.registrar("EMBARQUE",id,AccionAuditoria.ACTUALIZACION.name(),usuario(),"Se actualizó el embarque "+e.getFolio()); return response(e);
    }
    @Override @Transactional public EmbarqueResponse salida(Integer id) {
        Embarque e=buscar(id); if (e.getEstado()!=EstadoEmbarque.BORRADOR && e.getEstado()!=EstadoEmbarque.PROGRAMADO && e.getEstado()!=EstadoEmbarque.EN_PROCESO_CARGA) throw new InvalidEntryException("El embarque no está listo para salida");
        for (EmbarqueDetalle d:e.getDetalles()) {
            Producto p=d.getProducto(); BigDecimal global=nulo(p.getStockActual());
            InventarioSucursal inv=inventarios.findByProductoIdProductoAndSucursalIdSucursal(p.getIdProducto(),e.getSucursal().getIdSucursal()).orElseThrow(() -> new InvalidEntryException("Sin inventario para "+p.getNombre()));
            BigDecimal stock=nulo(inv.getStock()); if (stock.compareTo(d.getCantidad())<0 || global.compareTo(d.getCantidad())<0) throw new InvalidEntryException("Stock insuficiente para "+p.getNombre());
            inv.setStock(stock.subtract(d.getCantidad())); inventarios.save(inv); p.setStockActual(global.subtract(d.getCantidad())); productos.save(p);
            movimientos.save(MovimientoStock.builder().producto(p).sucursal(e.getSucursal()).tipoMovimiento(TipoMovimiento.EMBARQUE).cantidad(d.getCantidad()).stockAnterior(stock).stockNuevo(inv.getStock()).referencia(e.getFolio()).usuario(usuario()).observacion("Salida por embarque").build());
        }
        e.setEstado(EstadoEmbarque.EN_TRANSITO); e.setFechaSalida(LocalDateTime.now()); embarques.save(e); auditoria.registrar("EMBARQUE",id,"SALIDA",usuario(),"Se confirmó la salida del embarque "+e.getFolio()); return response(e);
    }
    @Override @Transactional public EmbarqueResponse recibir(Integer id, EmbarqueRecepcionRequest r) {
        Embarque e=buscar(id); if (e.getEstado()!=EstadoEmbarque.EN_TRANSITO) throw new InvalidEntryException("Solo se puede recibir un embarque en tránsito");
        Map<Integer,EmbarqueRecepcionRequest.Detalle> capturas=new HashMap<>(); for (var d:r.detalles()) capturas.put(d.idDetalle(),d);
        BigDecimal peso=BigDecimal.ZERO, importe=BigDecimal.ZERO;
        for (EmbarqueDetalle d:e.getDetalles()) { var c=capturas.get(d.getIdDetalle()); if(c==null) throw new InvalidEntryException("Falta recepción del detalle "+d.getProducto().getNombre()); d.setPesoReal(c.pesoReal()); d.setImporteReal(c.importeReal()); d.setMermaPeso(d.getPesoLocal().subtract(c.pesoReal())); d.setDiferenciaImporte(d.getImporteEsperado().subtract(c.importeReal())); peso=peso.add(c.pesoReal()); importe=importe.add(c.importeReal()); }
        e.setPesoRealTotal(peso); e.setImporteReal(importe); e.setMermaPeso(e.getPesoLocalTotal().subtract(peso)); e.setDiferenciaImporte(e.getImporteEsperado().subtract(importe)); e.setFechaRecepcion(LocalDateTime.now()); e.setEstado(EstadoEmbarque.RECIBIDO); if(r.observaciones()!=null) e.setObservaciones(r.observaciones()); embarques.save(e);
        auditoria.registrar("EMBARQUE",id,"RECEPCION",usuario(),"Recepción de "+e.getFolio()+". Merma: "+e.getMermaPeso()+" kg; diferencia: "+e.getDiferenciaImporte()); return response(e);
    }
    @Override @Transactional public EmbarqueResponse cancelar(Integer id) {
        Embarque e=buscar(id); if(e.getEstado()==EstadoEmbarque.RECIBIDO || e.getEstado()==EstadoEmbarque.CANCELADO) throw new InvalidEntryException("El embarque no se puede cancelar");
        if(e.getEstado()==EstadoEmbarque.EN_TRANSITO) for(EmbarqueDetalle d:e.getDetalles()) { Producto p=d.getProducto(); BigDecimal global=nulo(p.getStockActual()); InventarioSucursal inv=inventarios.findByProductoIdProductoAndSucursalIdSucursal(p.getIdProducto(),e.getSucursal().getIdSucursal()).orElse(InventarioSucursal.builder().producto(p).sucursal(e.getSucursal()).stock(BigDecimal.ZERO).build()); BigDecimal stock=nulo(inv.getStock()); inv.setStock(stock.add(d.getCantidad())); inventarios.save(inv); p.setStockActual(global.add(d.getCantidad())); productos.save(p); movimientos.save(MovimientoStock.builder().producto(p).sucursal(e.getSucursal()).tipoMovimiento(TipoMovimiento.EMBARQUE).cantidad(d.getCantidad()).stockAnterior(stock).stockNuevo(inv.getStock()).referencia(e.getFolio()).usuario(usuario()).observacion("Reversión de salida por cancelación").build()); }
        e.setEstado(EstadoEmbarque.CANCELADO); embarques.save(e); auditoria.registrar("EMBARQUE",id,"CANCELACION",usuario(),"Se canceló el embarque "+e.getFolio()); return response(e);
    }
    @Override @Transactional public EmbarqueResponse cambiarEstado(Integer id, EstadoEmbarque estado) {
        Embarque e=buscar(id); if(e.getEstado()==EstadoEmbarque.RECIBIDO||e.getEstado()==EstadoEmbarque.FINALIZADO||e.getEstado()==EstadoEmbarque.CANCELADO) throw new InvalidEntryException("El embarque ya está cerrado");
        e.setEstado(estado); embarques.save(e); auditoria.registrar("EMBARQUE",id,estado.name(),usuario(),"Cambio de estado del embarque "+e.getFolio()+" a "+estado); return response(e);
    }
    private Embarque buscar(Integer id){return embarques.findById(id).orElseThrow(() -> new NotFoundException("Embarque no encontrado"));}
    private BigDecimal nulo(BigDecimal b){return b==null?BigDecimal.ZERO:b;}
    private String generarFolio(){return "EMB-"+String.format("%06d", (embarques.findTopByOrderByIdEmbarqueDesc().map(e->e.getIdEmbarque()+1).orElse(1)));}
    private String usuario(){Authentication a=SecurityContextHolder.getContext().getAuthentication(); return a==null?"SISTEMA":a.getName();}
    private EmbarqueResponse response(Embarque e){ List<EmbarqueResponse.Detalle> ds=e.getDetalles().stream().map(d->new EmbarqueResponse.Detalle(d.getIdDetalle(),d.getProducto().getIdProducto(),d.getProducto().getNombre(),d.getProducto().getUnidadMedida(),d.getCantidad(),d.getPesoLocal(),d.getImporteEsperado(),d.getPesoReal(),d.getImporteReal(),d.getMermaPeso(),d.getDiferenciaImporte())).toList(); return new EmbarqueResponse(e.getIdEmbarque(),e.getFolio(),e.getSucursal().getIdSucursal(),e.getSucursal().getNombre(),e.getVehiculo().getIdVehiculo(),e.getVehiculo().getPlacas()+" - "+e.getVehiculo().getMarca()+" "+e.getVehiculo().getModelo(),e.getConductor().getIdPersona(),e.getConductor().getNombre()+" "+e.getConductor().getApellido(),e.getCliente()==null?null:e.getCliente().getIdCliente(),e.getCliente()==null?null:e.getCliente().getNombre()+" "+e.getCliente().getApellidoPaterno(),e.getTipoEmbarque(),e.getDestino(),e.getEstado(),e.getFechaProgramada(),e.getFechaSalida(),e.getFechaRecepcion(),e.getPesoLocalTotal(),e.getImporteEsperado(),e.getPesoRealTotal(),e.getImporteReal(),e.getMermaPeso(),e.getDiferenciaImporte(),e.getDescuentos(),e.getObservaciones(),ds); }
}
