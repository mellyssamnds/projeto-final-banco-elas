package com.bancoelas.service;

import com.bancoelas.dto.ConsultaTransacaoResponse;
import com.bancoelas.dto.ConsultaTransacaoResumoResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.repository.ContaRepository;
import com.bancoelas.repository.TransacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Somente leitura: nenhuma consulta altera saldo ou status de transação.
@Service
@Transactional(readOnly = true)
public class ConsultaTransacaoService {

    // Transações que exigem atenção no monitoramento de fraude
    private static final List<StatusTransacao> STATUS_MONITORADOS =
            List.of(StatusTransacao.SUSPEITA, StatusTransacao.EM_ANALISE);

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;

    public ConsultaTransacaoService(TransacaoRepository transacaoRepository,
                                    ContaRepository contaRepository) {
        this.transacaoRepository = transacaoRepository;
        this.contaRepository = contaRepository;
    }

    // GET /transacoes/{id}
    public ConsultaTransacaoResponse buscarPorId(Long id) {
        return transacaoRepository.findById(id)
                .map(ConsultaTransacaoResponse::de)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Transação não encontrada. ID: " + id));
    }

    // GET /contas/{id}/transacoes (extrato, da mais recente para a mais antiga)
    public List<ConsultaTransacaoResponse> listarExtrato(Long contaId) {
        validarConta(contaId);

        return transacaoRepository.findByContaIdOrderByDataHoraDescIdDesc(contaId)
                .stream()
                .map(ConsultaTransacaoResponse::de)
                .toList();
    }

    // GET /transacoes/suspeitas (SUSPEITA e EM_ANALISE, da mais recente para a mais antiga)
    // Também usado pela @Tool da assistente.
    public List<ConsultaTransacaoResponse> listarSuspeitas() {
        return transacaoRepository.findByStatusInOrderByDataHoraDescIdDesc(STATUS_MONITORADOS)
                .stream()
                .map(ConsultaTransacaoResponse::de)
                .toList();
    }

    // GET /contas/{id}/resumo
    public ConsultaTransacaoResumoResponse resumir(Long contaId) {
        validarConta(contaId);

        return new ConsultaTransacaoResumoResponse(
                contaId,
                transacaoRepository.countByContaIdAndStatus(contaId, StatusTransacao.APROVADA),
                transacaoRepository.countByContaIdAndStatus(contaId, StatusTransacao.EM_ANALISE),
                transacaoRepository.countByContaIdAndStatus(contaId, StatusTransacao.SUSPEITA)
        );
    }

    // Última transação da conta. Usado pela @Tool da assistente.
    // Lança NaoEncontradoException se a conta não existe ou ainda não tem transações.
    public ConsultaTransacaoResponse buscarUltima(Long contaId) {
        validarConta(contaId);

        return transacaoRepository.findFirstByContaIdOrderByDataHoraDescIdDesc(contaId)
                .map(ConsultaTransacaoResponse::de)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Nenhuma transação encontrada para a conta. ID: " + contaId));
    }

    private void validarConta(Long contaId) {
        if (!contaRepository.existsById(contaId)) {
            throw new NaoEncontradoException("Conta não encontrada. ID: " + contaId);
        }
    }
}
