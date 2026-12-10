package com.bancoelas.ai.tools;

import com.bancoelas.ai.dto.TransacaoToolDTO;
import com.bancoelas.dto.ConsultaTransacaoResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.service.ContaService;
import com.bancoelas.service.ConsultaTransacaoService;

import org.springframework.ai.tool.annotation.Tool;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class FinancialTools {

    private final ContaService contaService;

    private final ConsultaTransacaoService consultaTransacaoService;

    private final Long contaId;

    public FinancialTools(
            ContaService contaService,
            ConsultaTransacaoService consultaTransacaoService,
            Long contaId
    ) {
        this.contaService = contaService;
        this.consultaTransacaoService = consultaTransacaoService;
        this.contaId = contaId;
    }

    @Tool(description = """
            Consulta o saldo da conta associada
            à requisição atual.
            """)
    public Map<String, Object> consultarSaldo() {

        try {

            BigDecimal saldo =
                    contaService.consultarSaldo(contaId);

            return Map.of(
                    "saldo", saldo,
                    "moeda", "BRL"
            );

        } catch (NaoEncontradoException e) {

            return Map.of(
                    "erro", "Conta não encontrada."
            );
        }
    }

    @Tool(description = """
            Consulta a última transação da conta
            associada à requisição atual.
            """)
    public Object consultarUltimaTransacao() {

        try {

            ConsultaTransacaoResponse transacao =
                    consultaTransacaoService.buscarUltima(contaId);

            return TransacaoToolDTO.de(transacao);

        } catch (NaoEncontradoException e) {

            return Map.of(
                    "erro",
                    "Conta ou transação não encontrada."
            );
        }
    }

    @Tool(description = """
            Lista até dez transações suspeitas ou em análise
            da conta associada à requisição atual.
            """)
    public Map<String, Object> listarSuspeitas() {

        try {

            List<TransacaoToolDTO> suspeitas =
                    consultaTransacaoService
                            .listarExtrato(contaId)
                            .stream()
                            .filter(t ->
                                    t.status() == StatusTransacao.SUSPEITA
                                            || t.status() == StatusTransacao.EM_ANALISE
                            )
                            .sorted(
                                    Comparator.comparing(
                                            ConsultaTransacaoResponse::dataHora
                                    ).reversed()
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