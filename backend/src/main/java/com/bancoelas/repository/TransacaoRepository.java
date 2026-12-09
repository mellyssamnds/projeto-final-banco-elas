package com.bancoelas.repository;

import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    // Autorização: a transação foi iniciada por uma conta deste cliente?
    boolean existsByIdAndContaClienteId(Long id, Long clienteId);

    // Alimenta destino_novo: a origem já enviou uma transferência efetivada para este destino?
    boolean existsByContaIdAndContaDestinoIdAndTipoAndStatusIn(
            Long contaOrigemId,
            Long contaDestinoId,
            TipoTransacao tipo,
            Collection<StatusTransacao> status);

    // Alimenta transacoes_24h: início inclusivo, fim exclusivo
    long countByContaIdAndDataHoraGreaterThanEqualAndDataHoraLessThanAndStatusIn(
            Long contaId,
            LocalDateTime inicio,
            LocalDateTime fim,
            Collection<StatusTransacao> status);

    // ---- Consultas e monitoramento (ConsultaTransacaoService) ----
    // O desempate por id garante uma ordem estável quando duas transações têm a mesma dataHora.

    // Extrato: transações da conta, da mais recente para a mais antiga
    List<Transacao> findByContaIdOrderByDataHoraDescIdDesc(Long contaId);

    // Última transação da conta (usada pela @Tool da assistente)
    Optional<Transacao> findFirstByContaIdOrderByDataHoraDescIdDesc(Long contaId);

    // Monitoramento: transações em determinados status, da mais recente para a mais antiga
    List<Transacao> findByStatusInOrderByDataHoraDescIdDesc(Collection<StatusTransacao> status);

    // Resumo da conta: quantidade de transações por status
    long countByContaIdAndStatus(Long contaId, StatusTransacao status);
}
