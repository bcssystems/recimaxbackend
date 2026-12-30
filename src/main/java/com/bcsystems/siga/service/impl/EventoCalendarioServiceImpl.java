package com.bcsystems.siga.service.impl;

import com.bcsystems.siga.domain.*;
import com.bcsystems.siga.domain.en.TipoEventoCalendario;
import com.bcsystems.siga.dto.*;
import com.bcsystems.siga.exception.NotFoundException;
import com.bcsystems.siga.repository.*;
import com.bcsystems.siga.service.EventoCalendarioService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class EventoCalendarioServiceImpl implements EventoCalendarioService {
    private final EventoCalendarioRepository repo;
    private final PersonaRepository personas;
    private final RecoleccionRepository recolecciones;
    private final EmbarqueRepository embarques;
    public EventoCalendarioServiceImpl(EventoCalendarioRepository repo, PersonaRepository personas, RecoleccionRepository recolecciones, EmbarqueRepository embarques) {
        this.repo=repo; this.personas=personas; this.recolecciones=recolecciones; this.embarques=embarques;
    }
    public List<EventoCalendarioResponse> listar(LocalDateTime inicio, LocalDateTime fin) {
        List<EventoCalendarioResponse> result=new ArrayList<>();
        (inicio!=null&&fin!=null?repo.findByFechaInicioBetween(inicio,fin):repo.findAll()).stream().map(this::out).forEach(result::add);
        recolecciones.findAll().stream().filter(x->x.getFechaEstimada()!=null&&enRango(x.getFechaEstimada(),inicio,fin)).forEach(x->result.add(new EventoCalendarioResponse(-x.getIdRecoleccion(),"Recolección "+x.getFolio(),TipoEventoCalendario.RECOLECCION,x.getFechaEstimada(),null,x.getChofer()==null?null:x.getChofer().getIdPersona(),x.getChofer()==null?null:x.getChofer().getNombre(),x.getEstado().name(),"RECOLECCION",x.getIdRecoleccion(),x.getComentarios())));
        embarques.findAll().stream().filter(x->x.getFechaProgramada()!=null&&enRango(x.getFechaProgramada(),inicio,fin)).forEach(x->result.add(new EventoCalendarioResponse(-x.getIdEmbarque(),"Embarque "+x.getFolio(),TipoEventoCalendario.EMBARQUE,x.getFechaProgramada(),null,x.getConductor().getIdPersona(),x.getConductor().getNombre(),x.getEstado().name(),"EMBARQUE",x.getIdEmbarque(),x.getObservaciones())));
        return result;
    }
    private boolean enRango(LocalDateTime d,LocalDateTime i,LocalDateTime f){return i==null||f==null||((d.isEqual(i)||d.isAfter(i))&&(d.isEqual(f)||d.isBefore(f)));}
    public EventoCalendarioResponse obtener(Integer id){return out(repo.findById(id).orElseThrow(()->new NotFoundException("Evento no encontrado")));}
    @Transactional public EventoCalendarioResponse crear(EventoCalendarioRequest r){return out(repo.save(in(r,new EventoCalendario())));}
    @Transactional public EventoCalendarioResponse actualizar(Integer id,EventoCalendarioRequest r){return out(repo.save(in(r,repo.findById(id).orElseThrow(()->new NotFoundException("Evento no encontrado")))));}
    @Transactional public void eliminar(Integer id){repo.deleteById(id);}
    private EventoCalendario in(EventoCalendarioRequest r,EventoCalendario e){e.setTitulo(r.titulo());e.setTipo(r.tipo());e.setFechaInicio(r.fechaInicio());e.setFechaFin(r.fechaFin());e.setResponsable(r.idResponsable()==null?null:personas.findById(r.idResponsable()).orElseThrow(()->new NotFoundException("Responsable no encontrado")));e.setEstado(r.estado());e.setEntidad(r.entidad());e.setEntidadId(r.entidadId());e.setComentarios(r.comentarios());return e;}
    private EventoCalendarioResponse out(EventoCalendario e){return new EventoCalendarioResponse(e.getIdEvento(),e.getTitulo(),e.getTipo(),e.getFechaInicio(),e.getFechaFin(),e.getResponsable()==null?null:e.getResponsable().getIdPersona(),e.getResponsable()==null?null:e.getResponsable().getNombre()+" "+e.getResponsable().getApellido(),e.getEstado(),e.getEntidad(),e.getEntidadId(),e.getComentarios());}
}
