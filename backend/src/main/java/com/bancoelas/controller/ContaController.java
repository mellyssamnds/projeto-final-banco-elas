package com.bancoelas.controller;

import com.bancoelas.dto.ContaRequest;
import com.bancoelas.dto.ContaResponse;
import com.bancoelas.service.ContaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

//Identifica a classe como controller REST
@RestController
@Tag(name = "Contas", description = "Abertura de contas e consulta de dados e saldo")
@RequestMapping("/contas")
public class ContaController {

    private final ContaService contaService;

    public ContaController(ContaService contaService) {
        this.contaService = contaService;
    }

    // Abertura de conta bancária
    @PostMapping
    public ResponseEntity<ContaResponse> criar(
            @RequestBody @Valid ContaRequest request
    ) {

        ContaResponse conta = contaService.criar(request);

        URI local = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(conta.id())
                .toUri();

        return ResponseEntity.created(local).body(conta);
    }

    // Consulta de conta pelo ID
    @GetMapping("/{id}")
    public ContaResponse buscarPorId(@PathVariable Long id) {

        return contaService.buscarPorId(id);
    }

    @GetMapping("/numero/{numeroConta}")
    public ResponseEntity<ContaResponse> buscarPorNumeroConta(
            @PathVariable String numeroConta
    ) {
        return ResponseEntity.ok(
                contaService.buscarPorNumeroConta(numeroConta)
        );
    }
}
