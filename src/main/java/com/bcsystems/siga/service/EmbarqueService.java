package com.bcsystems.siga.service;
import com.bcsystems.siga.domain.en.EstadoEmbarque;
import com.bcsystems.siga.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface EmbarqueService {
    Page<EmbarqueResponse> listar(EstadoEmbarque estado, Pageable pageable);
    EmbarqueResponse obtener(Integer id);
    EmbarqueResponse crear(EmbarqueRequest request);
    EmbarqueResponse actualizar(Integer id, EmbarqueRequest request);
    EmbarqueResponse salida(Integer id);
    EmbarqueResponse recibir(Integer id, EmbarqueRecepcionRequest request);
    EmbarqueResponse cancelar(Integer id);
    EmbarqueResponse cambiarEstado(Integer id, EstadoEmbarque estado);
}
