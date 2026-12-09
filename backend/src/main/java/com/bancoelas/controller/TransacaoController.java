
package com.bancoelas.controller;

import org.springframework.security.access.prepost.PreAuthorize;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.dto.TransacaoResponseDTO;
import com.bancoelas.service.TransacaoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Transações", description = "Depósito, saque e transferência, com análise de risco de fraude")
@RequestMapping("/transacoes")
public class TransacaoController {

    private final TransacaoService transacaoService;

    public TransacaoController(
            TransacaoService transacaoService) {

        this.transacaoService = transacaoService;
    }

    @PostMapping
    @PreAuthorize("@autorizacao.podeMovimentar(#request)")
    public ResponseEntity<TransacaoResponseDTO> realizar(
            @Valid @RequestBody TransacaoRequestDTO request) {

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}

