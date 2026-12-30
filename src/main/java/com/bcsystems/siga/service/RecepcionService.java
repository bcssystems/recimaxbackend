package com.bcsystems.siga.service;

import com.bcsystems.siga.dto.RecepcionRequest;
import com.bcsystems.siga.dto.RecepcionResponse;

import java.util.List;
import java.util.Map;

public interface RecepcionService {
    List<RecepcionResponse> listar(String search, Integer idSucursal);
    List<RecepcionResponse> listarTodos();
    RecepcionResponse obtenerPorId(Integer id);
    RecepcionResponse crear(RecepcionRequest request);
    RecepcionResponse guardarEnEspera(RecepcionRequest request);
    RecepcionResponse actualizarEspera(Integer id, RecepcionRequest request);
    RecepcionResponse reanudarEspera(Integer id);
    RecepcionResponse finalizarEspera(Integer id);
    void cancelarEspera(Integer id);
    List<RecepcionResponse> listarEsperasPorCaja(Integer idCaja);
    void eliminar(Integer id);
    Map<String, Object> stats();
}
