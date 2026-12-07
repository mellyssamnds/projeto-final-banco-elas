package com.bancoelas.repository;

import com.bancoelas.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    //Valida se o CPF já existe
    boolean existsByCpf(String cpf);
}
