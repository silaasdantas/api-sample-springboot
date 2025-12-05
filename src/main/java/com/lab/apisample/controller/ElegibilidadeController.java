package com.lab.apisample.controller;

import com.lab.apisample.model.response.ElegibilidadeResponse;
import com.lab.apisample.service.ElegibilidadeService;

import jakarta.validation.constraints.NotBlank;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@Slf4j
@Validated
@RestController
@RequestMapping("/api/v1/portabilidades")
@RequiredArgsConstructor
public class ElegibilidadeController {

    private final ElegibilidadeService elegibilidadeService;

    @GetMapping("/elegibilidade")
    public Mono<ResponseEntity<ElegibilidadeResponse>> getElegibilidade(
            @RequestParam @NotBlank(message = "idCliente é obrigatório")
            String idCliente,
            @RequestParam(required = false)
            String idConta,
            @RequestParam(required = false)
            String idEmpresaPagadora) {

        log.info("[REQUEST] GET /elegibilidade idCliente={}, idConta={}, idEmpresaPagadora={}",
                idCliente, idConta, idEmpresaPagadora);

        return elegibilidadeService.avaliarElegibilidade(idCliente, idConta, idEmpresaPagadora)
                .map(response -> ResponseEntity.ok(response))
                .doOnError(ex -> log.error("[ERRO] Falha ao avaliar elegibilidade", ex));
    }
}
