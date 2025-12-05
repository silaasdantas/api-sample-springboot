package com.lab.apisample.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ElegibilidadeResponse {
    private boolean elegivel;
    private String motivo;
    private String publico;
}
