package com.bancoelas.controller;

import com.bancoelas.dto.ConsultaTransacaoResponse;
import com.bancoelas.dto.ConsultaTransacaoResumoResponse;
import com.bancoelas.service.ConsultaTransacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Somente consultas (GET). A criação de transações fica no TransacaoController.
@RestController
@Tag(name = "Consultas e monitoramento", description = "Extrato, detalhe de transação e monitoramento de fraude")
public class ConsultaTransacaoController {

    private final ConsultaTransacaoService consultaService;

    public ConsultaTransacaoController(ConsultaTransacaoService consultaService) {
        this.consultaService = consultaService;
    }

    @GetMapping("/transacoes/{id}")
    @Operation(summary = "Consulta o resultado de uma transação")
    public ConsultaTransacaoResponse buscarPorId(@PathVariable Long id) {
        return consultaService.buscarPorId(id);
    }

    @GetMapping("/contas/{id}/transacoes")
    @Operation(summary = "Extrato da conta, da transação mais recente para a mais antiga")
    public List<ConsultaTransacaoResponse> listarExtrato(@PathVariable Long id) {
        return consultaService.listarExtrato(id);
    }

    // O caminho fixo "suspeitas" tem prioridade sobre "/transacoes/{id}"
    @GetMapping("/transacoes/suspeitas")
    @Operation(summary = "Lista transações com status SUSPEITA ou EM_ANALISE")
    public List<ConsultaTransacaoResponse> listarSuspeitas() {
        return consultaService.listarSuspeitas();
    }

    @GetMapping("/contas/{id}/resumo")
    @Operation(summary = "Total de transações APROVADA, EM_ANALISE e SUSPEITA da conta")
    public ConsultaTransacaoResumoResponse resumir(@PathVariable Long id) {
        return consultaService.resumir(id);
    }
}
