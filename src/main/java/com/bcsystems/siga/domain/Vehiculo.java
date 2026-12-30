package com.bcsystems.siga.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.envers.Audited;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Audited
@Entity
@Getter @Setter @Builder @AllArgsConstructor @NoArgsConstructor
@Table(name = "vehiculo", uniqueConstraints = @UniqueConstraint(name = "uk_vehiculo_placas", columnNames = "placas"))
public class Vehiculo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idVehiculo;
    @Column(nullable = false, length = 20) private String placas;
    @Column(nullable = false, length = 80) private String marca;
    @Column(nullable = false, length = 80) private String modelo;
    @Column(length = 60) private String tipo;
    @Column(precision = 19, scale = 2) private BigDecimal capacidadKg;
    @Column(length = 40) private String numeroEconomico;
    @Column(nullable = false) @Builder.Default private Boolean activo = true;
    @Column(columnDefinition = "TEXT") private String observaciones;
    @CreationTimestamp @Column(nullable = false, updatable = false) private LocalDateTime fechaCreacion;
    @UpdateTimestamp @Column(nullable = false) private LocalDateTime fechaActualizacion;
}
