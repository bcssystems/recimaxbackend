package com.bcsystems.siga.service;
import com.bcsystems.siga.dto.*;
import java.util.List;
public interface VehiculoService {
    List<VehiculoResponse> listar(Boolean activos);
    VehiculoResponse obtener(Integer id);
    VehiculoResponse crear(VehiculoRequest request);
    VehiculoResponse actualizar(Integer id, VehiculoRequest request);
    void eliminar(Integer id);
}
