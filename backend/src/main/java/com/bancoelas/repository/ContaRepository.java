package com.bancoelas.repository;

import com.bancoelas.model.Conta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    // RN02: verifica se o número da conta já existe
    boolean existsByNumeroConta(String numeroConta);
}
