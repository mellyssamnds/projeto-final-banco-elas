
package com.bancoelas.service;

import com.bancoelas.dto.TransacaoRequestDTO;
import com.bancoelas.exception.RegraNegocioException;
import com.bancoelas.repository.TransacaoRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

import com.bancoelas.model.Conta;
import com.bancoelas.model.TipoConta;

import com.bancoelas.model.Transacao;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.CategoriaTransacao;

import com.bancoelas.model.RiscoFraude;

import com.bancoelas.dto.TransacaoResponseDTO;
import com.bancoelas.exception.NaoEncontradoException;
import com.bancoelas.model.StatusConta;
import com.bancoelas.repository.ContaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.bancoelas.integration.AnaliseFraudeClient;
import com.bancoelas.integration.AnaliseFraudeRequest;
import com.bancoelas.integration.AnaliseFraudeResponse;

import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class TransacaoService {

    private static final List<StatusTransacao> STATUS_EFETIVADOS =
            List.of(
                    StatusTransacao.APROVADA,
                    StatusTransacao.EM_ANALISE
            );

    private final TransacaoRepository transacaoRepository;
    private final ContaRepository contaRepository;

    private final AnaliseFraudeClient analiseFraudeClient;

    public TransacaoService(
            TransacaoRepository transacaoRepository,
            ContaRepository contaRepository,
            AnaliseFraudeClient analiseFraudeClient) {

        this.transacaoRepository = transacaoRepository;
        this.contaRepository = contaRepository;
        this.analiseFraudeClient = analiseFraudeClient;
    }


    @Transactional
    public TransacaoResponseDTO realizar(
            TransacaoRequestDTO request) {

        validarRequisicao(request);

        Transacao transacao = switch (request.tipo()) {

            case DEPOSITO -> {
                Conta contaDestino =
                        buscarContaAtiva(request.contaDestinoId());

                yield depositar(request, contaDestino);
            }

            case SAQUE -> {
                Conta contaOrigem =
                        buscarContaAtiva(request.contaOrigemId());

                yield sacar(request, contaOrigem);
            }

            case TRANSFERENCIA -> {

                Conta contaOrigem =
                        buscarContaAtiva(request.contaOrigemId());

                Conta contaDestino =
                        buscarContaAtiva(request.contaDestinoId());

                validarSaldoDisponivel(
                        contaOrigem, request.valor());

                LocalDateTime agora = LocalDateTime.now();

                RiscoFraude riscoFraude = null;
                Double probabilidadeFraude = null;

                // RN05: Consultar o detector antes de movimentar os saldos.
                if (dadosFraudeValidos(contaOrigem, contaDestino, agora)) {

                    AnaliseFraudeRequest requisicaoFraude =
                            construirRequisicaoFraude(
                                    request,
                                    contaOrigem,
                                    contaDestino,
                                    agora
                            );

                    Optional<AnaliseFraudeResponse> respostaFraude =
                            analiseFraudeClient.analisarRisco(requisicaoFraude);

                    if (respostaFraude.isPresent()) {

                        probabilidadeFraude =
                                respostaFraude.get().probabilidade();

                        riscoFraude =
                                classificarRisco(probabilidadeFraude);
                    }
                }

                yield transferir(
                        request,
                        contaOrigem,
                        contaDestino,
                        riscoFraude,
                        probabilidadeFraude,
                        agora
                );
            }
        };

        return TransacaoResponseDTO.de(transacao);
    }


    // RN03: Valor da transação deve ser positivo.
    private void validarValor(BigDecimal valor) {

        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RegraNegocioException(
                    "Valor da transação deve ser maior que zero.");
        }

        if (valor.scale() > 2 ||
                valor.compareTo(new BigDecimal("9999999999999.99")) > 0) {
            throw new RegraNegocioException(
                    "Valor da transação excede a precisão permitida.");
        }
    }

    private void validarRequisicao(TransacaoRequestDTO request) {

        if (request == null) {
            throw new RegraNegocioException(
                    "Dados da transação são obrigatórios.");
        }

        if (request.tipo() == null) {
            throw new RegraNegocioException(
                    "Tipo de transação é obrigatório.");
        }

        validarValor(request.valor());

        switch (request.tipo()) {

            case DEPOSITO -> {

                validarIdConta(request.contaDestinoId(), "destino");

                if (request.contaOrigemId() != null) {
                    throw new RegraNegocioException(
                            "Depósito não deve possuir conta de origem.");
                }
            }

            case SAQUE -> {

                validarIdConta(request.contaOrigemId(), "origem");

                if (request.contaDestinoId() != null) {
                    throw new RegraNegocioException(
                            "Saque não deve possuir conta de destino.");
                }
            }

            case TRANSFERENCIA -> {

                validarIdConta(request.contaOrigemId(), "origem");
                validarIdConta(request.contaDestinoId(), "destino");

                if (request.modalidade() == null
                        || request.modalidade() == Modalidade.NAO_SE_APLICA) {

                    throw new RegraNegocioException(
                            "Transferência deve possuir modalidade PIX ou TED.");
                }

                if (request.contaOrigemId().equals(request.contaDestinoId())) {
                    throw new RegraNegocioException(
                            "As contas de origem e destino devem ser diferentes.");
                }
            }
        }
    }

    private void validarIdConta(Long id, String identificacao) {

        if (id == null || id <= 0) {
            throw new RegraNegocioException(
                    "Conta de " + identificacao + " inválida.");
        }
    }

    // RN04: Verificar disponibilidade financeira.
    private void validarSaldoDisponivel(Conta conta, BigDecimal valor) {

        BigDecimal saldoDisponivel = conta.getSaldo();

        if (conta.getTipo() == TipoConta.CORRENTE) {
            saldoDisponivel = saldoDisponivel.add(
                    conta.getLimiteChequeEspecial());
        }

        if (saldoDisponivel.compareTo(valor) < 0) {
            throw new RegraNegocioException("Saldo insuficiente.");
        }
    }

    private void creditar(Conta conta, BigDecimal valor) {

        BigDecimal novoSaldo = conta.getSaldo().add(valor);

        if (novoSaldo.compareTo(
                new BigDecimal("9999999999999.99")) > 0) {
            throw new RegraNegocioException(
                    "Saldo excede o limite permitido.");
        }

        conta.setSaldo(novoSaldo);
    }

    private void debitar(Conta conta, BigDecimal valor) {

        validarSaldoDisponivel(conta, valor);

        conta.setSaldo(conta.getSaldo().subtract(valor));
    }

    private Transacao depositar(TransacaoRequestDTO request,
                                Conta contaDestino) {

        creditar(contaDestino, request.valor());

        Transacao transacao = new Transacao();

        transacao.setConta(contaDestino);
        transacao.setTipo(TipoTransacao.DEPOSITO);
        transacao.setValor(request.valor());
        transacao.setModalidade(Modalidade.NAO_SE_APLICA);
        transacao.setCategoria(CategoriaTransacao.DEPOSITO);
        transacao.setStatus(StatusTransacao.APROVADA);

        return transacaoRepository.save(transacao);
    }

    private Transacao sacar(TransacaoRequestDTO request,
                            Conta contaOrigem) {

        debitar(contaOrigem, request.valor());

        Transacao transacao = new Transacao();

        transacao.setConta(contaOrigem);
        transacao.setTipo(TipoTransacao.SAQUE);
        transacao.setValor(request.valor());
        transacao.setModalidade(Modalidade.NAO_SE_APLICA);

        transacao.setCategoria(
                request.categoria() != null
                        ? request.categoria()
                        : CategoriaTransacao.NAO_IDENTIFICADA
        );

        transacao.setStatus(StatusTransacao.APROVADA);

        return transacaoRepository.save(transacao);
    }


    private Transacao transferir(TransacaoRequestDTO request,
                                 Conta contaOrigem,
                                 Conta contaDestino,
                                 RiscoFraude riscoFraude,
                                 Double probabilidadeFraude,
                                 LocalDateTime agora) {

        validarSaldoDisponivel(contaOrigem, request.valor());

        Transacao transacao = new Transacao();

        transacao.setConta(contaOrigem);
        transacao.setContaDestino(contaDestino);
        transacao.setTipo(TipoTransacao.TRANSFERENCIA);
        transacao.setDataHora(agora);
        transacao.setValor(request.valor());
        transacao.setModalidade(request.modalidade());

        transacao.setCategoria(
                request.categoria() != null
                        ? request.categoria()
                        : CategoriaTransacao.NAO_IDENTIFICADA
        );

        // RN05: Tratamento do resultado da análise de fraude.
        if (riscoFraude == null
                || probabilidadeFraude == null
                || !Double.isFinite(probabilidadeFraude)
                || probabilidadeFraude < 0
                || probabilidadeFraude > 1) {

            transacao.setStatus(StatusTransacao.PENDENTE);

        } else {

            transacao.setRiscoFraude(riscoFraude);
            transacao.setProbabilidadeFraude(probabilidadeFraude);

            switch (riscoFraude) {

                case BAIXO -> {
                    debitar(contaOrigem, request.valor());
                    creditar(contaDestino, request.valor());

                    transacao.setStatus(StatusTransacao.APROVADA);
                }

                case MEDIO -> {
                    debitar(contaOrigem, request.valor());
                    creditar(contaDestino, request.valor());

                    transacao.setStatus(StatusTransacao.EM_ANALISE);
                }


                case ALTO -> {
                    transacao.setStatus(StatusTransacao.SUSPEITA);
                }
            }
        }

        return transacaoRepository.save(transacao);
    }

    // Temporário: substituir pela integração com ContaService (P2).
    private Conta buscarContaAtiva(Long id) {

        Conta conta = contaRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException(
                        "Conta não encontrada. ID: " + id));

        if (conta.getStatus() != StatusConta.ATIVA) {
            throw new RegraNegocioException(
                    "Conta não está ativa. ID: " + id);
        }

        return conta;
    }

    private boolean dadosFraudeValidos(
            Conta contaOrigem,
            Conta contaDestino,
            LocalDateTime agora) {

        return contaOrigem.getCliente() != null
                && contaOrigem.getCliente().getDataNascimento() != null
                && contaOrigem.getCliente().getDataNascimento()
                .isBefore(agora.toLocalDate())
                && contaDestino.getDataAbertura() != null
                && !contaDestino.getDataAbertura()
                .isAfter(agora.toLocalDate());
    }

    private AnaliseFraudeRequest construirRequisicaoFraude(
            TransacaoRequestDTO request,
            Conta contaOrigem,
            Conta contaDestino,
            LocalDateTime agora) {

        int idadeCliente = Period.between(
                contaOrigem.getCliente().getDataNascimento(),
                agora.toLocalDate()
        ).getYears();

        long idadeContaDestino = ChronoUnit.DAYS.between(
                contaDestino.getDataAbertura(),
                agora.toLocalDate()
        );

        boolean destinoConhecido =
                transacaoRepository
                        .existsByContaIdAndContaDestinoIdAndTipoAndStatusIn(
                                contaOrigem.getId(),
                                contaDestino.getId(),
                                TipoTransacao.TRANSFERENCIA,
                                STATUS_EFETIVADOS
                        );

        long transacoes24h =
                transacaoRepository
                        .countByContaIdAndDataHoraGreaterThanEqualAndDataHoraLessThanAndStatusIn(
                                contaOrigem.getId(),
                                agora.minusHours(24),
                                agora,
                                STATUS_EFETIVADOS
                        );

        CategoriaTransacao categoria =
                request.categoria() != null
                        ? request.categoria()
                        : CategoriaTransacao.NAO_IDENTIFICADA;

        return new AnaliseFraudeRequest(
                agora.toString(),
                idadeCliente,
                contaOrigem.getTipo().name().toLowerCase(Locale.ROOT),
                "transferencia",
                request.modalidade().name().toLowerCase(Locale.ROOT),
                categoria.name().toLowerCase(Locale.ROOT),
                request.valor(),
                contaOrigem.getSaldo(),
                destinoConhecido ? "nao" : "sim",
                idadeContaDestino,
                transacoes24h
        );
    }

    private RiscoFraude classificarRisco(double probabilidade) {

        if (probabilidade >= 0.80) {
            return RiscoFraude.ALTO;
        }

        if (probabilidade >= 0.50) {
            return RiscoFraude.MEDIO;
        }

        return RiscoFraude.BAIXO;
    }
}
