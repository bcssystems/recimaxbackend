package com.bcsystems.siga.service.impl;

import com.bcsystems.siga.domain.Vehiculo;
import com.bcsystems.siga.domain.en.AccionAuditoria;
import com.bcsystems.siga.dto.*;
import com.bcsystems.siga.exception.*;
import com.bcsystems.siga.repository.VehiculoRepository;
import com.bcsystems.siga.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class VehiculoServiceImpl implements VehiculoService {
    private final VehiculoRepository repository;
    private final AuditoriaService auditoria;
    public VehiculoServiceImpl(VehiculoRepository repository, AuditoriaService auditoria) { this.repository = repository; this.auditoria = auditoria; }
    public List<VehiculoResponse> listar(Boolean activos) { return repository.findAll().stream().filter(v -> activos == null || v.getActivo().equals(activos)).map(this::response).toList(); }
    public VehiculoResponse obtener(Integer id) { return response(repository.findById(id).orElseThrow(() -> new NotFoundException("Vehículo no encontrado"))); }
    @Transactional public VehiculoResponse crear(VehiculoRequest r) {
        if (repository.existsByPlacasIgnoreCase(r.placas())) throw new InvalidEntryException("Ya existe un vehículo con esas placas");
        Vehiculo v = repository.save(Vehiculo.builder().placas(r.placas().trim().toUpperCase()).marca(r.marca()).modelo(r.modelo()).tipo(r.tipo()).capacidadKg(r.capacidadKg()).numeroEconomico(r.numeroEconomico()).activo(r.activo() == null || r.activo()).observaciones(r.observaciones()).build());
        auditoria.registrar("VEHICULO", v.getIdVehiculo(), AccionAuditoria.CREACION.name(), usuario(), "Se creó el vehículo " + v.getPlacas());
        return response(v);
    }
    @Transactional public VehiculoResponse actualizar(Integer id, VehiculoRequest r) {
        Vehiculo v = repository.findById(id).orElseThrow(() -> new NotFoundException("Vehículo no encontrado"));
        if (repository.existsByPlacasIgnoreCaseAndIdVehiculoNot(r.placas(), id)) throw new InvalidEntryException("Ya existe otro vehículo con esas placas");
        v.setPlacas(r.placas().trim().toUpperCase()); v.setMarca(r.marca()); v.setModelo(r.modelo()); v.setTipo(r.tipo()); v.setCapacidadKg(r.capacidadKg()); v.setNumeroEconomico(r.numeroEconomico()); if (r.activo() != null) v.setActivo(r.activo()); v.setObservaciones(r.observaciones());
        repository.save(v); auditoria.registrar("VEHICULO", id, AccionAuditoria.ACTUALIZACION.name(), usuario(), "Se actualizó el vehículo " + v.getPlacas()); return response(v);
    }
    @Transactional public void eliminar(Integer id) { Vehiculo v = repository.findById(id).orElseThrow(() -> new NotFoundException("Vehículo no encontrado")); v.setActivo(false); repository.save(v); auditoria.registrar("VEHICULO", id, AccionAuditoria.ELIMINACION.name(), usuario(), "Se desactivó el vehículo " + v.getPlacas()); }
    private String usuario() { Authentication a = SecurityContextHolder.getContext().getAuthentication(); return a == null ? "SISTEMA" : a.getName(); }
    private VehiculoResponse response(Vehiculo v) { return new VehiculoResponse(v.getIdVehiculo(), v.getPlacas(), v.getMarca(), v.getModelo(), v.getTipo(), v.getCapacidadKg(), v.getNumeroEconomico(), v.getActivo(), v.getObservaciones(), v.getFechaCreacion()); }
}
