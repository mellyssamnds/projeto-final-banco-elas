package com.bancoelas.security;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.repository.ContaRepository;
import com.bancoelas.repository.TransacaoRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// Regras de "dono": usadas nos @PreAuthorize dos controllers, ex.: @PreAuthorize("@autorizacao.contaDoCliente(#id)")
@Component("autorizacao")
public class Autorizacao {

    private final ContaRepository contaRepository;
    private final TransacaoRepository transacaoRepository;

    public Autorizacao(ContaRepository contaRepository, TransacaoRepository transacaoRepository) {
        this.contaRepository = contaRepository;
        this.transacaoRepository = transacaoRepository;
    }

    // Id do cliente autenticado (null se não houver login)
    public static Long clienteIdAtual() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return (a != null && a.getPrincipal() instanceof Long id) ? id : null;
    }

    public boolean ehOCliente(Long clienteId) {
        Long atual = clienteIdAtual();
        return atual != null && atual.equals(clienteId);
    }

    public boolean contaDoCliente(Long contaId) {
        Long atual = clienteIdAtual();
        return atual != null && contaId != null && contaRepository.existsByIdAndClienteId(contaId, atual);
    }

    public boolean transacaoDoCliente(Long transacaoId) {
        Long atual = clienteIdAtual();
        return atual != null && transacaoId != null
                && transacaoRepository.existsByIdAndContaClienteId(transacaoId, atual);
    }

    // Depósito: a conta de destino é do cliente. Saque e transferência: a conta de origem é do cliente.
    // Campos ausentes ficam para a validação do DTO/serviço (400/409).
    public boolean podeMovimentar(TransacaoRequestDTO r) {
        if (r == null || r.tipo() == null) return true;
        Long conta = switch (r.tipo()) {
            case DEPOSITO -> r.contaDestinoId();
            case SAQUE, TRANSFERENCIA -> r.contaOrigemId();
        };
        return conta == null || contaDoCliente(conta);
    }
}
