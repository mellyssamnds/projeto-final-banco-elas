package com.bancoelas.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.bancoelas.security.Autorizacao;
import java.util.List;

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
    @PreAuthorize("@autorizacao.ehOCliente(#request.clienteId())")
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

    // Contas do cliente autenticado (a mais antiga primeiro)
    @GetMapping("/minhas")
    public List<ContaResponse> minhas() {
        return contaService.listarPorCliente(Autorizacao.clienteIdAtual());
    }

    // Consulta de conta pelo ID
    @GetMapping("/{id}")
    @PreAuthorize("@autorizacao.contaDoCliente(#id)")
    public ContaResponse buscarPorId(@PathVariable Long id) {

        return contaService.buscarPorId(id);
    }
}
