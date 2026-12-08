package com.bancoelas.ai.tools;

import com.bancoelas.ai.dto.TransacaoToolDTO;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.service.ContaService;
import com.bancoelas.service.ConsultaTransacaoService;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@Profile("ai-test")
public class FinancialTools {

    private final ContaService contaService;
    private final ConsultaTransacaoService consultaTransacaoService;
    private final Long contaTesteId;

    public FinancialTools(
            ContaService contaService,
            ConsultaTransacaoService consultaTransacaoService,
            @Value("${ai.test.conta-id}") Long contaTesteId
    ) {
        this.contaService = contaService;
        this.consultaTransacaoService = consultaTransacaoService;
        this.contaTesteId = contaTesteId;
    }

    // TOOL 1 - Consultar saldo

    @Tool(
            name = "consultarSaldo",
            description = """
            Consulta o saldo atual da conta associada
            ao atendimento, em reais.
            Operação exclusivamente de leitura.
            """
    )
    public Object consultarSaldo() {

        try {
            return Map.of(
                    "saldo", contaService.consultarSaldo(contaTesteId),
                    "moeda", "BRL"
            );

        } catch (NaoEncontradoException e) {
            return Map.of(
                    "erro", "Conta não encontrada."
            );
        }
    }

    // TOOL 2 - Consultar última transação

    @Tool(
            name = "consultarUltimaTransacao",
            description = """
            Consulta a transação mais recente da conta
            associada ao atendimento.
            Retorna tipo, valor, data, status e risco.
            Operação exclusivamente de leitura.
            """
    )
    public Object consultarUltimaTransacao() {

        try {
            return TransacaoToolDTO.de(
                    consultaTransacaoService.buscarUltima(contaTesteId)
            );

        } catch (NaoEncontradoException e) {
            return Map.of(
                    "erro", "Conta ou transação não encontrada."
            );
        }
    }

    // TOOL 3 - Listar transações suspeitas

    @Tool(
            name = "listarSuspeitas",
            description = """
            Lista até dez transações recentes da conta
            associada ao atendimento com status
            SUSPEITA ou EM_ANALISE.
            Não autoriza ou desbloqueia transações.
            """
    )
    public Object listarSuspeitas() {

        try {
            List<TransacaoToolDTO> suspeitas =
                    consultaTransacaoService
                            .listarExtrato(contaTesteId)
                            .stream()
                            .filter(transacao ->
                                    transacao.status() == StatusTransacao.SUSPEITA
                                            ||
                                            transacao.status() == StatusTransacao.EM_ANALISE
                            )
                            .limit(10)
                            .map(TransacaoToolDTO::de)
                            .toList();

            return Map.of(
                    "quantidadeRetornada", suspeitas.size(),
                    "transacoes", suspeitas
            );

        } catch (NaoEncontradoException e) {
            return Map.of(
                    "erro", "Conta não encontrada."
            );
        }
    }
}