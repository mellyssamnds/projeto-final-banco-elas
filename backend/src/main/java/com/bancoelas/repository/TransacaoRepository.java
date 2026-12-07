package com.bancoelas.repository;

import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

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
}
