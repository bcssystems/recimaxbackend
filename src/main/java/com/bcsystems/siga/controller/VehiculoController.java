package com.bcsystems.siga.controller;
import com.bcsystems.siga.dto.*;
import com.bcsystems.siga.service.VehiculoService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/vehiculos")
public class VehiculoController {
    private final VehiculoService service;
    public VehiculoController(VehiculoService service) { this.service = service; }
    @GetMapping @PreAuthorize("hasAuthority('VEHICULOS_VER')") public ResponseEntity<?> listar(@RequestParam(required=false) Boolean activos) { return ResponseEntity.ok(service.listar(activos)); }
    @GetMapping("/{id}") @PreAuthorize("hasAuthority('VEHICULOS_VER')") public ResponseEntity<VehiculoResponse> obtener(@PathVariable Integer id) { return ResponseEntity.ok(service.obtener(id)); }
    @PostMapping @PreAuthorize("hasAuthority('VEHICULOS_CREAR')") public ResponseEntity<VehiculoResponse> crear(@Valid @RequestBody VehiculoRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(r)); }
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('VEHICULOS_EDITAR')") public ResponseEntity<VehiculoResponse> actualizar(@PathVariable Integer id, @Valid @RequestBody VehiculoRequest r) { return ResponseEntity.ok(service.actualizar(id, r)); }
    @DeleteMapping("/{id}") @PreAuthorize("hasAuthority('VEHICULOS_ELIMINAR')") public ResponseEntity<Void> eliminar(@PathVariable Integer id) { service.eliminar(id); return ResponseEntity.noContent().build(); }
}
