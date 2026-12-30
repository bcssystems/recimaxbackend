package com.bcsystems.siga.controller;

import com.bcsystems.siga.dto.RecepcionRequest;
import com.bcsystems.siga.dto.RecepcionResponse;
import com.bcsystems.siga.service.RecepcionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/recepciones")
public class RecepcionController {

    private final RecepcionService recepcionService;

    public RecepcionController(RecepcionService recepcionService) {
        this.recepcionService = recepcionService;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_VER','VENTAS_VER')")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(recepcionService.stats());
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_VER','VENTAS_VER')")
    public ResponseEntity<List<RecepcionResponse>> listar(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer idSucursal) {
        return ResponseEntity.ok(recepcionService.listar(search, idSucursal));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_VER','VENTAS_VER')")
    public ResponseEntity<RecepcionResponse> obtenerPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(recepcionService.obtenerPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_CREAR','VENTAS_CREAR')")
    public ResponseEntity<RecepcionResponse> crear(@Valid @RequestBody RecepcionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recepcionService.crear(request));
    }

    @GetMapping("/caja/{idCaja}/espera")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_VER','VENTAS_VER')")
    public ResponseEntity<List<RecepcionResponse>> listarEsperas(@PathVariable Integer idCaja) {
        return ResponseEntity.ok(recepcionService.listarEsperasPorCaja(idCaja));
    }

    @PostMapping("/espera")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_CREAR','VENTAS_CREAR')")
    public ResponseEntity<RecepcionResponse> guardarEnEspera(@Valid @RequestBody RecepcionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recepcionService.guardarEnEspera(request));
    }

    @PutMapping("/{id}/espera")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_CREAR','VENTAS_CREAR')")
    public ResponseEntity<RecepcionResponse> actualizarEspera(@PathVariable Integer id, @Valid @RequestBody RecepcionRequest request) {
        return ResponseEntity.ok(recepcionService.actualizarEspera(id, request));
    }

    @GetMapping("/{id}/reanudar")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_VER','VENTAS_VER')")
    public ResponseEntity<RecepcionResponse> reanudarEspera(@PathVariable Integer id) {
        return ResponseEntity.ok(recepcionService.reanudarEspera(id));
    }

    @PostMapping("/{id}/finalizar-espera")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_CREAR','VENTAS_CREAR')")
    public ResponseEntity<RecepcionResponse> finalizarEspera(@PathVariable Integer id) {
        return ResponseEntity.ok(recepcionService.finalizarEspera(id));
    }

    @DeleteMapping("/{id}/cancelar-espera")
    @PreAuthorize("hasAnyAuthority('RECEPCIONES_CREAR','VENTAS_CREAR')")
    public ResponseEntity<Void> cancelarEspera(@PathVariable Integer id) {
        recepcionService.cancelarEspera(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('RECEPCIONES_ELIMINAR')")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        recepcionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
