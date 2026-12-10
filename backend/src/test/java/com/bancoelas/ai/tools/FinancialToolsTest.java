package com.bancoelas.ai.tools;

import com.bancoelas.ai.dto.TransacaoToolDTO;
import com.bancoelas.dto.ConsultaTransacaoResponse;
import com.bancoelas.exception.NaoEncontradoException;

import com.bancoelas.model.StatusTransacao;
import com.bancoelas.model.RiscoFraude;
import com.bancoelas.model.TipoTransacao;
import com.bancoelas.model.Modalidade;
import com.bancoelas.model.CategoriaTransacao;

import com.bancoelas.service.ContaService;
import com.bancoelas.service.ConsultaTransacaoService;

import org.springframework.ai.tool.annotation.Tool;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// Ferramentas da Elisa: somente leitura (RN10) e sempre sobre a conta associada à requisição.
@ExtendWith(MockitoExtension.class)
class FinancialToolsTest {

    private static final Long CONTA_TESTE = 7L;

    @Mock
    private ContaService contaService;

    @Mock
    private ConsultaTransacaoService consultaService;

    private FinancialTools tools;

    @BeforeEach
    void setUp() {
        tools = new FinancialTools(contaService, consultaService, CONTA_TESTE);
    }

    private ConsultaTransacaoResponse transacao(long id, StatusTransacao status, RiscoFraude risco) {
        return new ConsultaTransacaoResponse(id, TipoTransacao.TRANSFERENCIA, CONTA_TESTE, 8L,
                "99000001", "99000002",
                new BigDecimal("50.25"), Modalidade.PIX, CategoriaTransacao.MERCADO,
                LocalDateTime.of(2026, 12, 8, 18, 24), status, risco, 0.9);
    }

    // ---------- consultarSaldo ----------

    @Test
    void consultarSaldo_deveRetornarSaldoEMoedaDaContaDeTeste() {
        when(contaService.consultarSaldo(CONTA_TESTE)).thenReturn(new BigDecimal("350.00"));

        Map<?, ?> resultado = assertInstanceOf(Map.class, tools.consultarSaldo());

        assertEquals(new BigDecimal("350.00"), resultado.get("saldo"));
        assertEquals("BRL", resultado.get("moeda"));
    }

    @Test
    void consultarSaldo_contaInexistente_deveRetornarErroSemLancarExcecao() {
        when(contaService.consultarSaldo(CONTA_TESTE))
                .thenThrow(new NaoEncontradoException("Conta não encontrada. ID: 7"));

        Map<?, ?> resultado = assertInstanceOf(Map.class, tools.consultarSaldo());

        assertEquals("Conta não encontrada.", resultado.get("erro"));
    }

    // ---------- consultarUltimaTransacao ----------

    @Test
    void consultarUltimaTransacao_deveRetornarSomenteOsCamposDoToolDto() {

        when(consultaService.buscarUltima(CONTA_TESTE))
                .thenReturn(transacao(
                        13L,
                        StatusTransacao.SUSPEITA,
                        RiscoFraude.ALTO
                ));

        TransacaoToolDTO dto = assertInstanceOf(
                TransacaoToolDTO.class,
                tools.consultarUltimaTransacao()
        );

        assertEquals(TipoTransacao.TRANSFERENCIA, dto.tipo());
        assertEquals(new BigDecimal("50.25"), dto.valor());
        assertEquals(StatusTransacao.SUSPEITA, dto.status());
        assertEquals(RiscoFraude.ALTO, dto.riscoFraude());
    }

    @Test
    void consultarUltimaTransacao_semTransacoes_deveRetornarErroSemLancarExcecao() {
        when(consultaService.buscarUltima(CONTA_TESTE))
                .thenThrow(new NaoEncontradoException("Nenhuma transação encontrada para a conta. ID: 7"));

        Map<?, ?> resultado = assertInstanceOf(Map.class, tools.consultarUltimaTransacao());

        assertEquals("Conta ou transação não encontrada.", resultado.get("erro"));
    }

    @Test
    void listarSuspeitas_deveFiltrarSomenteSuspeitaEEmAnalise() {
        when(consultaService.listarExtrato(CONTA_TESTE)).thenReturn(List.of(
                transacao(5L, StatusTransacao.SUSPEITA, RiscoFraude.ALTO),
                transacao(4L, StatusTransacao.APROVADA, RiscoFraude.BAIXO),
                transacao(3L, StatusTransacao.EM_ANALISE, RiscoFraude.MEDIO),
                transacao(2L, StatusTransacao.PENDENTE, null)));

        Map<?, ?> resultado = assertInstanceOf(Map.class, tools.listarSuspeitas());
        List<?> transacoes = assertInstanceOf(List.class, resultado.get("transacoes"));

        assertEquals(2, resultado.get("quantidadeRetornada"));
        assertEquals(2, transacoes.size());
        Set<StatusTransacao> status = transacoes.stream()
                .map(t -> ((TransacaoToolDTO) t).status())
                .collect(Collectors.toSet());
        assertEquals(Set.of(StatusTransacao.SUSPEITA, StatusTransacao.EM_ANALISE), status);
    }


    @Test
    void listarSuspeitas_deveLimitarADezTransacoes() {
        List<ConsultaTransacaoResponse> extrato = new ArrayList<>();
        IntStream.rangeClosed(1, 12)
                .forEach(i -> extrato.add(transacao(i, StatusTransacao.SUSPEITA, RiscoFraude.ALTO)));
        when(consultaService.listarExtrato(CONTA_TESTE)).thenReturn(extrato);

        Map<?, ?> resultado = assertInstanceOf(Map.class, tools.listarSuspeitas());

        assertEquals(10, resultado.get("quantidadeRetornada"));
        assertEquals(10, ((List<?>) resultado.get("transacoes")).size());
    }

    @Test
    void listarSuspeitas_semSuspeitas_deveRetornarListaVazia() {
        when(consultaService.listarExtrato(CONTA_TESTE))
                .thenReturn(List.of(transacao(1L, StatusTransacao.APROVADA, RiscoFraude.BAIXO)));

        Map<?, ?> resultado = assertInstanceOf(Map.class, tools.listarSuspeitas());

        assertEquals(0, resultado.get("quantidadeRetornada"));
        assertTrue(((List<?>) resultado.get("transacoes")).isEmpty());
    }

    @Test
    void listarSuspeitas_contaInexistente_deveRetornarErroSemLancarExcecao() {
        when(consultaService.listarExtrato(CONTA_TESTE))
                .thenThrow(new NaoEncontradoException("Conta não encontrada. ID: 7"));

        Map<?, ?> resultado = assertInstanceOf(Map.class, tools.listarSuspeitas());

        assertEquals("Conta não encontrada.", resultado.get("erro"));
    }

    // ---------- RN10: a assistente nunca movimenta dinheiro ----------

    @Test
    void asFerramentasConsultamSomenteOsServicosDeLeitura() {
        when(contaService.consultarSaldo(CONTA_TESTE)).thenReturn(BigDecimal.TEN);
        when(consultaService.buscarUltima(CONTA_TESTE))
                .thenReturn(transacao(1L, StatusTransacao.APROVADA, RiscoFraude.BAIXO));
        when(consultaService.listarExtrato(CONTA_TESTE)).thenReturn(List.of());

        tools.consultarSaldo();
        tools.consultarUltimaTransacao();
        tools.listarSuspeitas();

        verify(contaService).consultarSaldo(CONTA_TESTE);
        verify(consultaService).buscarUltima(CONTA_TESTE);
        verify(consultaService).listarExtrato(CONTA_TESTE);
        verifyNoMoreInteractions(contaService, consultaService);
    }

    @Test
    void aClasseExpoeExatamenteTresFerramentasDeLeitura() {
        Set<String> nomes = Arrays.stream(FinancialTools.class.getDeclaredMethods())
                .filter(m -> m.isAnnotationPresent(Tool.class))
                .map(Method::getName)
                .collect(Collectors.toSet());

        assertEquals(Set.of("consultarSaldo", "consultarUltimaTransacao", "listarSuspeitas"), nomes);
    }

    @Test
    void nenhumaFerramentaRecebeParametros() {
        // Sem parâmetros, a LLM não consegue escolher outra conta nem informar valores.
        boolean algumaComParametros = Arrays.stream(FinancialTools.class.getDeclaredMethods())
                .filter(m -> m.isAnnotationPresent(Tool.class))
                .anyMatch(m -> m.getParameterCount() > 0);

        assertTrue(!algumaComParametros);
    }

    @Test
    void ferramentasDevemConsultarAContaAssociada() {

        FinancialTools ferramentasConta1 = new FinancialTools(
                contaService,
                consultaService,
                1L
        );

        FinancialTools ferramentasConta2 = new FinancialTools(
                contaService,
                consultaService,
                2L
        );

        when(contaService.consultarSaldo(1L))
                .thenReturn(new BigDecimal("966.00"));

        when(contaService.consultarSaldo(2L))
                .thenReturn(new BigDecimal("1500.00"));

        Map<?, ?> saldo1 = assertInstanceOf(Map.class, ferramentasConta1.consultarSaldo());
        Map<?, ?> saldo2 = assertInstanceOf(Map.class, ferramentasConta2.consultarSaldo());
        assertEquals(new BigDecimal("966.00"), saldo1.get("saldo"));
        assertEquals(new BigDecimal("1500.00"), saldo2.get("saldo"));

        verify(contaService).consultarSaldo(1L);
        verify(contaService).consultarSaldo(2L);
    }
}