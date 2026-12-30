package com.bcsystems.siga.domain;
import com.bcsystems.siga.domain.en.EstadoRecoleccion;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.envers.Audited;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Audited @Entity @Getter @Setter @Builder @AllArgsConstructor @NoArgsConstructor
@Table(name="recoleccion", uniqueConstraints=@UniqueConstraint(name="uk_recoleccion_folio", columnNames="folio"))
public class Recoleccion {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Integer idRecoleccion;
 @Column(nullable=false,length=30) private String folio;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="id_cliente",nullable=false) private Cliente cliente;
 @Column(nullable=false,length=500) private String direccion;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="id_producto",nullable=false) private Producto producto;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="id_vehiculo") private Vehiculo vehiculo;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="id_chofer") private Persona chofer;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="id_sucursal",nullable=false) private Sucursal sucursal;
 @Column(precision=19,scale=2) private BigDecimal precioPactado;
 @Column(precision=19,scale=2) private BigDecimal precioFinal;
 @Column(precision=19,scale=2) private BigDecimal pesoEstimado;
 @Column(precision=19,scale=2) private BigDecimal pesoReal;
 @Column(precision=19,scale=2) private BigDecimal importeFinal;
 private LocalDateTime fechaEstimada;
 private LocalDateTime fechaCompletada;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) @Builder.Default private EstadoRecoleccion estado=EstadoRecoleccion.PENDIENTE;
 @Column(columnDefinition="TEXT") private String comentarios;
 @OneToOne(fetch=FetchType.LAZY) @JoinColumn(name="id_recepcion") private Recepcion compraGenerada;
 @CreationTimestamp @Column(nullable=false,updatable=false) private LocalDateTime fechaCreacion;
}
