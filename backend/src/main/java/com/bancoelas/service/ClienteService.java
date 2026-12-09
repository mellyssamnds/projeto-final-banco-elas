package com.bancoelas.service;

import com.bancoelas.dto.ClienteRequest;
import com.bancoelas.dto.ClienteResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.model.Cliente;
import com.bancoelas.repository.ClienteRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final PasswordEncoder passwordEncoder;

    public ClienteService(ClienteRepository clienteRepository, PasswordEncoder passwordEncoder){
        this.clienteRepository = clienteRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest request) {
        // RN01: CPF único
        if (clienteRepository.existsByCpf(request.cpf())) {
            throw new RegraNegocioException("Já existe um cliente cadastrado com este CPF.");
        }

        // E-mail único: ele é o login
        if (clienteRepository.existsByEmailIgnoreCase(request.email())) {
            throw new RegraNegocioException("Já existe um cliente cadastrado com este e-mail.");
        }

        Cliente cliente = new Cliente();
        cliente.setNome(request.nome());
        cliente.setCpf(request.cpf());
        cliente.setEmail(request.email());
        cliente.setDataNascimento(request.dataNascimento());
        if (request.senha() != null) {
            cliente.setSenhaHash(passwordEncoder.encode(request.senha()));
        }

        return ClienteResponse.de(clienteRepository.save(cliente));
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        return clienteRepository.findAll().stream()
                .map(ClienteResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscarPorId(Long id) {
        Cliente cliente = clienteRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado."));
        return ClienteResponse.de(cliente);
    }
}
