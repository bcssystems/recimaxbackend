package com.bcsystems.siga.domain;

import com.bcsystems.siga.domain.en.*;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.envers.Audited;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Audited
@Entity
@Getter @Setter @Builder @AllArgsConstructor @NoArgsConstructor
@Table(name = "embarque", uniqueConstraints = @UniqueConstraint(name = "uk_embarque_folio", columnNames = "folio"))
public class Embarque {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Integer idEmbarque;
    @Column(nullable = false, length = 30) private String folio;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_sucursal", nullable = false) private Sucursal sucursal;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_vehiculo", nullable = false) private Vehiculo vehiculo;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_conductor", nullable = false) private Persona conductor;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_cliente") private Cliente cliente;
    @Enumerated(EnumType.STRING) @Column(length = 20) @Builder.Default private TipoEmbarque tipoEmbarque = TipoEmbarque.VENTA;
    @Column(length = 150) private String destino;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) @Builder.Default private EstadoEmbarque estado = EstadoEmbarque.BORRADOR;
    private LocalDateTime fechaSalida;
    private LocalDateTime fechaRecepcion;
    private LocalDateTime fechaProgramada;
    @Column(precision = 19, scale = 2) private BigDecimal pesoLocalTotal;
    @Column(precision = 19, scale = 2) private BigDecimal importeEsperado;
    @Column(precision = 19, scale = 2) private BigDecimal pesoRealTotal;
    @Column(precision = 19, scale = 2) private BigDecimal importeReal;
    @Column(precision = 19, scale = 2) private BigDecimal mermaPeso;
    @Column(precision = 19, scale = 2) private BigDecimal diferenciaImporte;
    @Column(precision = 19, scale = 2) private BigDecimal descuentos;
    @Column(columnDefinition = "TEXT") private String observaciones;
    @Column(length = 100) private String usuarioCreacion;
    @CreationTimestamp @Column(nullable = false, updatable = false) private LocalDateTime fechaCreacion;
    @OneToMany(mappedBy = "embarque", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default private List<EmbarqueDetalle> detalles = new ArrayList<>();
}
