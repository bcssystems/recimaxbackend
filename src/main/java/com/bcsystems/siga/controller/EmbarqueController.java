package com.bcsystems.siga.controller;
import com.bcsystems.siga.domain.en.EstadoEmbarque;
import com.bcsystems.siga.dto.*;
import com.bcsystems.siga.service.EmbarqueService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/embarques")
public class EmbarqueController {
 private final EmbarqueService service; public EmbarqueController(EmbarqueService service){this.service=service;}
 @GetMapping @PreAuthorize("hasAuthority('EMBARQUES_VER')") public ResponseEntity<Page<EmbarqueResponse>> listar(@RequestParam(required=false) EstadoEmbarque estado,@PageableDefault(size=20,sort="idEmbarque",direction=Sort.Direction.DESC) Pageable p){return ResponseEntity.ok(service.listar(estado,p));}
 @GetMapping("/{id}") @PreAuthorize("hasAuthority('EMBARQUES_VER')") public ResponseEntity<EmbarqueResponse> obtener(@PathVariable Integer id){return ResponseEntity.ok(service.obtener(id));}
 @PostMapping @PreAuthorize("hasAuthority('EMBARQUES_CREAR')") public ResponseEntity<EmbarqueResponse> crear(@Valid @RequestBody EmbarqueRequest r){return ResponseEntity.status(HttpStatus.CREATED).body(service.crear(r));}
 @PutMapping("/{id}") @PreAuthorize("hasAuthority('EMBARQUES_EDITAR')") public ResponseEntity<EmbarqueResponse> actualizar(@PathVariable Integer id,@Valid @RequestBody EmbarqueRequest r){return ResponseEntity.ok(service.actualizar(id,r));}
 @PostMapping("/{id}/salida") @PreAuthorize("hasAuthority('EMBARQUES_SALIDA')") public ResponseEntity<EmbarqueResponse> salida(@PathVariable Integer id){return ResponseEntity.ok(service.salida(id));}
 @PostMapping("/{id}/recepcion") @PreAuthorize("hasAuthority('EMBARQUES_RECEPCION')") public ResponseEntity<EmbarqueResponse> recibir(@PathVariable Integer id,@Valid @RequestBody EmbarqueRecepcionRequest r){return ResponseEntity.ok(service.recibir(id,r));}
 @PostMapping("/{id}/cancelar") @PreAuthorize("hasAuthority('EMBARQUES_CANCELAR')") public ResponseEntity<EmbarqueResponse> cancelar(@PathVariable Integer id){return ResponseEntity.ok(service.cancelar(id));}
 @PostMapping("/{id}/estado") @PreAuthorize("hasAuthority('EMBARQUES_EDITAR')") public ResponseEntity<EmbarqueResponse> estado(@PathVariable Integer id,@RequestParam EstadoEmbarque estado){return ResponseEntity.ok(service.cambiarEstado(id,estado));}
}
