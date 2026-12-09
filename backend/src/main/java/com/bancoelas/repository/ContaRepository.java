package com.bancoelas.repository;

import com.bancoelas.model.Conta;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    // RN02: verifica se o número da conta já existe
    boolean existsByNumeroConta(String numeroConta);

    // Autorização: a conta pertence a este cliente?
    boolean existsByIdAndClienteId(Long id, Long clienteId);

    // Contas do cliente (a mais antiga primeiro)
    List<Conta> findByClienteIdOrderByIdAsc(Long clienteId);

    Optional<Conta> findFirstByClienteIdOrderByIdAsc(Long clienteId);

    // Bloqueio pessimista para movimentações financeiras
    // Protege o registro contra alterações concorrentes enquanto a transação estiver aberta
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Conta c WHERE c.id = :id")
    // na JPQL, utilizamos Conta, que é o nome da entidade Java, não o nome da tabela no banco
    Optional<Conta> buscarPorIdComBloqueio(@Param("id") Long id);
}
