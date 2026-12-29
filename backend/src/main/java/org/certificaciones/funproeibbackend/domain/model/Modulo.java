package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "modulo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Modulo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_modulo")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_programa", nullable = false)
    private Programa programa;

    @Column(name = "nombre", nullable = false, length = 255)
    private String nombre;

    @Column(name = "orden", nullable = false)
    private Integer orden;
}
