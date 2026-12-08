
package com.bancoelas.controller;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.dto.TransacaoResponseDTO;
import com.bancoelas.service.TransacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/transacoes")
public class TransacaoController {

    private final TransacaoService transacaoService;

    public TransacaoController(
            TransacaoService transacaoService) {

        this.transacaoService = transacaoService;
    }

    @PostMapping
    public ResponseEntity<TransacaoResponseDTO> realizar(
            @Valid @RequestBody TransacaoRequestDTO request) {

        TransacaoResponseDTO response =
                transacaoService.realizar(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}

