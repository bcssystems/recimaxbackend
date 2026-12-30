package com.bcsystems.siga.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDateTime;

@Audited
@Entity
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
@Table(name = "fondo_caja_inicial")
public class FondoCajaInicial {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idFondo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_caja", nullable = false)
    private Caja caja;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_tipo_pago", nullable = false)
    private TipoPago tipoPago;

    @Column(nullable = false)
    private Double monto;

    @Column(nullable = false)
    private Double saldoActual;

    @Column(nullable = false)
    private LocalDateTime fechaApertura;
}
