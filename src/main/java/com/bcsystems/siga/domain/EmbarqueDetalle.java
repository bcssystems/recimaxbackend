package com.bcsystems.siga.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import java.math.BigDecimal;

@Audited
@Entity
@Getter @Setter @Builder @AllArgsConstructor @NoArgsConstructor
@Table(name = "embarque_detalle")
public class EmbarqueDetalle {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Integer idDetalle;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_embarque", nullable = false) private Embarque embarque;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "id_producto", nullable = false) private Producto producto;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal cantidad;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal pesoLocal;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal importeEsperado;
    @Column(precision = 19, scale = 2) private BigDecimal pesoReal;
    @Column(precision = 19, scale = 2) private BigDecimal importeReal;
    @Column(precision = 19, scale = 2) private BigDecimal mermaPeso;
    @Column(precision = 19, scale = 2) private BigDecimal diferenciaImporte;
}
