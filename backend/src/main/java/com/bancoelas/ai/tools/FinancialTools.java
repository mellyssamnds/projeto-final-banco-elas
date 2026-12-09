package com.bancoelas.ai.tools;

import com.bancoelas.ai.dto.TransacaoToolDTO;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.service.ContaService;
import com.bancoelas.service.ConsultaTransacaoService;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.bancoelas.model.Conta;
import com.bancoelas.repository.ContaRepository;

import java.util.List;
import java.util.Map;

@Component
public class FinancialTools {

    private final ContaService contaService;
    private final ConsultaTransacaoService consultaTransacaoService;
    private final Long contaId;
    private final ContaRepository contaRepository;

    // Usado pelo Spring: com usuária autenticada, as ferramentas consultam a conta dela
    @Autowired
    public FinancialTools(
            ContaService contaService,
            ConsultaTransacaoService consultaTransacaoService,
            @Value("${ai.conta-id}") Long contaId,
            ContaRepository contaRepository
    ) {
        this.contaService = contaService;
        this.consultaTransacaoService = consultaTransacaoService;
        this.contaId = contaId;
        this.contaRepository = contaRepository;
    }

    // Sem repositório (testes unitários) ou sem login, usa a conta de demonstração (ai.conta-id)
    public FinancialTools(
            ContaService contaService,
            ConsultaTransacaoService consultaTransacaoService,
            Long contaId
    ) {
        this(contaService, consultaTransacaoService, contaId, null);
    }

    // Conta da usuária autenticada (a mais antiga dela); senão, a conta de demonstração
    private Long contaAtual() {
        if (contaRepository != null) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof Long clienteId) {
                return contaRepository.findFirstByClienteIdOrderByIdAsc(clienteId)
                        .map(Conta::getId)
                        .orElseThrow(() -> new NaoEncontradoException("Conta não encontrada."));
            }
        }
        return contaId;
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
                    "saldo", contaService.consultarSaldo(contaAtual()),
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
                    consultaTransacaoService.buscarUltima(contaAtual())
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
                            .listarExtrato(contaAtual())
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