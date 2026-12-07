package com.grupo52.os.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Modelo {
    private Long id;
    private String nome;
    private Marca marca;
}
