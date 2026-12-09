package com.bancoelas.service;

import com.bancoelas.dto.ContaRequest;
import com.bancoelas.dto.ContaResponse;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.model.Cliente;
import com.bancoelas.model.Conta;
import com.bancoelas.model.StatusConta;
import com.bancoelas.model.TipoConta;
import com.bancoelas.repository.ClienteRepository;
import com.bancoelas.repository.ContaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class ContaService {

    private static final BigDecimal LIMITE_CHEQUE_ESPECIAL_PADRAO =
            new BigDecimal("500.00");

    /* Dois repositories porque não podemos permitir a abertura de uma conta para uma cliente que não
    esteja cadastrada no sistema */

    private final ContaRepository contaRepository;
    private final ClienteRepository clienteRepository;

    public ContaService(
            ContaRepository contaRepository,
            ClienteRepository clienteRepository
    ) {
        this.contaRepository = contaRepository;
        this.clienteRepository = clienteRepository;
    }

    @Transactional
    public ContaResponse criar(ContaRequest request) {

        // Verifica se a cliente existe
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new NaoEncontradoException(
                        "Cliente não encontrado."
                ));

        // Cria uma nova conta
        Conta conta = new Conta();

        conta.setCliente(cliente);
        conta.setNumeroConta(gerarNumeroConta());
        conta.setTipo(request.tipo());
        conta.setSaldo(BigDecimal.ZERO);
        conta.setStatus(StatusConta.ATIVA);
        conta.setDataAbertura(LocalDate.now());

        // Define o limite de acordo com o tipo da conta
        if (request.tipo() == TipoConta.CORRENTE) {
            conta.setLimiteChequeEspecial(
                    LIMITE_CHEQUE_ESPECIAL_PADRAO
            );
        } else {
            conta.setLimiteChequeEspecial(BigDecimal.ZERO);
        }

        // Salva a conta e converte para DTO de resposta
        return ContaResponse.de(contaRepository.save(conta));
    }

    // RN02: gera um número de conta único
    private String gerarNumeroConta() {

        String numeroConta;

        do {
            numeroConta = String.format(
                    "%08d", //Número da conta de 8 dígitos
                    ThreadLocalRandom.current()
                            .nextInt(100_000_000)
            );

        } while (contaRepository.existsByNumeroConta(numeroConta));

        return numeroConta;
    }

    // Busca uma conta pelo ID ou lança exceção
    private Conta buscarConta(Long id) {

        return contaRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Conta não encontrada."
                ));
    }

    // Consulta os dados de uma conta pelo ID - retorna um ContaResponse
    @Transactional(readOnly = true)
    public ContaResponse buscarPorId(Long id) {

        Conta conta = buscarConta(id);

        return ContaResponse.de(conta);
    }

    // Busca uma conta e impede operações em contas bloqueadas - retorna a própria entidade Conta
    @Transactional(readOnly = true)
    public Conta buscarContaAtiva(Long id) {

        Conta conta = buscarConta(id);

        if (conta.getStatus() == StatusConta.BLOQUEADA) {
            throw new RegraNegocioException(
                    "A conta está bloqueada."
            );
        }

        return conta;
    }

    // Busca uma conta ativa com bloqueio pessimista
    // Exige uma transação já iniciada pelo serviço de movimentações (P3)
    @Transactional(propagation = Propagation.MANDATORY)
    public Conta buscarContaAtivaComBloqueio(Long id) {

        Conta conta = contaRepository.buscarPorIdComBloqueio(id)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Conta não encontrada."
                ));

        // Impede movimentações financeiras em contas bloqueadas
        if (conta.getStatus() == StatusConta.BLOQUEADA) {
            throw new RegraNegocioException(
                    "A conta está bloqueada."
            );
        }

        return conta;
    }

    // Consulta o saldo real da conta
    @Transactional(readOnly = true)
    //BigDecimal evita problemas de precisão monetária
    public BigDecimal consultarSaldo(Long id) {

        Conta conta = buscarConta(id);

        return conta.getSaldo();
    }

    @Transactional(readOnly = true)
    public ContaResponse buscarPorNumeroConta(String numeroConta) {

        Conta conta = contaRepository
                .findByNumeroConta(numeroConta)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Conta não encontrada."
                ));

        return ContaResponse.de(conta);
    }
}
