const CHAVE_CONTA = "bancoElas.contaId";
const CHAVE_SALDO_OCULTO = "bancoElas.saldoOculto";

const estado = {
    conta: null,
    cliente: null,
    extrato: null,
    filtroMonitoramento: null
};

const el = (id) => document.getElementById(id);

/* ---------- Avisos ---------- */

function avisar(mensagem, { tipo = "erro", detalhes = [] } = {}) {
    const aviso = document.createElement("div");
    aviso.className = `aviso${tipo === "sucesso" ? " aviso--sucesso" : ""}`;
    aviso.innerHTML = `<strong>${escaparHtml(mensagem)}</strong>` +
        (detalhes.length ? `<ul>${detalhes.map((d) => `<li>${escaparHtml(d)}</li>`).join("")}</ul>` : "");
    el("avisos").appendChild(aviso);
    setTimeout(() => aviso.remove(), detalhes.length ? 7000 : 4500);
}

function avisarErro(erro) {
    avisar(erro.message, { detalhes: erro.detalhes || [] });
}

async function comBotaoCarregando(botao, texto, acao) {
    const original = botao.innerHTML;
    botao.disabled = true;
    botao.textContent = texto;
    try {
        return await acao();
    } finally {
        botao.disabled = false;
        botao.innerHTML = original;
    }
}

/* ---------- Telas ---------- */

function mostrarTela(nome) {
    el("tela-acesso").classList.toggle("escondido", nome !== "acesso");
    el("tela-painel").classList.toggle("escondido", nome !== "painel");
    el("botao-sair").classList.toggle("escondido", nome !== "painel");
    el("chat-botao").classList.toggle("escondido", nome !== "painel");
    if (nome !== "painel") fecharChat();
    window.scrollTo(0, 0);
}

async function entrar(contaId) {
    const conta = await api.buscarConta(contaId);
    const cliente = await api.buscarCliente(conta.clienteId);

    estado.conta = conta;
    estado.cliente = cliente;
    localStorage.setItem(CHAVE_CONTA, conta.id);

    mostrarTela("painel");
    renderizarCabecalho();
    await carregarMovimentacoes();
}

async function entrarPorNumero(numeroConta) {

    const conta = await api.buscarContaPorNumero(numeroConta);

    await entrar(conta.id);
}

function sair() {
    estado.conta = null;
    estado.cliente = null;
    estado.extrato = null;
    estado.filtroMonitoramento = null;
    renderizarMonitoramento();
    localStorage.removeItem(CHAVE_CONTA);
    sessionStorage.removeItem("bancoElas.conversa");
    el("chat-mensagens").innerHTML = "";
    el("chat-sugestoes").classList.remove("escondido");
    el("form-acesso").reset();
    mostrarTela("acesso");
}

/* ---------- Painel ---------- */

function renderizarCabecalho() {
    const { conta, cliente } = estado;
    const saldo = Number(conta.saldo);
    const limite = Number(conta.limiteChequeEspecial);

    el("saudacao-nome").textContent = `Olá, ${formatar.primeiroNome(cliente.nome)}!`;
    el("saudacao-data").textContent = formatar.dataPorExtenso();

    el("saldo-valor").textContent = formatar.moeda(saldo);
    el("saldo-detalhe").textContent = limite > 0
        ? `Limite do cheque especial: ${formatar.moeda(limite)} · Disponível para uso: ${formatar.moeda(saldo + limite)}`
        : "Disponível para uso: " + formatar.moeda(saldo);

    const partes = [
        formatar.tipoConta(conta.tipo),
        `Nº ${conta.numeroConta}`
    ];
    if (conta.status === "BLOQUEADA") partes.push("Conta bloqueada");
    el("saldo-conta").innerHTML = partes.map((p) => `<span>${escaparHtml(p)}</span>`).join(" · ");

    aplicarSaldoOculto();
}

function aplicarSaldoOculto() {
    const oculto = localStorage.getItem(CHAVE_SALDO_OCULTO) === "sim";
    const botao = el("botao-ocultar-saldo");
    ["saldo-valor", "saldo-detalhe"].forEach((id) => {
        el(id).style.filter = oculto ? "blur(8px)" : "";
    });
    botao.setAttribute("aria-pressed", String(oculto));
    botao.setAttribute("aria-label", oculto ? "Mostrar saldo" : "Ocultar saldo");
}

async function recarregarConta() {
    estado.conta = await api.buscarConta(estado.conta.id);
    renderizarCabecalho();
}

async function carregarMovimentacoes() {
    const contaId = estado.conta.id;
    const [extrato, resumo] = await Promise.allSettled([
        api.listarExtrato(contaId),
        api.buscarResumo(contaId)
    ]);

    if (resumo.status === "fulfilled") {
        el("resumo-aprovadas").textContent = resumo.value.aprovadas;
        el("resumo-analise").textContent = resumo.value.emAnalise;
        el("resumo-suspeitas").textContent = resumo.value.suspeitas;
    }

    const lista = el("lista-movimentacoes");
    if (extrato.status === "rejected") {
        estado.extrato = null;
        lista.innerHTML = `<li class="lista-vazia">Não foi possível carregar o extrato agora.</li>`;
        return;
    }

    estado.extrato = extrato.value;
    renderizarMonitoramento();

    lista.innerHTML = extrato.value.length
        ? extrato.value.map(itemMovimentacao).join("")
        : `<li class="lista-vazia">Nenhuma movimentação por aqui ainda.</li>`;
}

function descreverMovimentacao(t) {
    const minhaConta = estado.conta.id;

    if (t.tipo === "DEPOSITO") {
        return {
            titulo: "Depósito recebido",
            entrada: true,
            simbolo: "+"
        };
    }

    if (t.tipo === "SAQUE") {
        return {
            titulo: "Saque",
            entrada: false,
            simbolo: "−"
        };
    }

    const enviada = t.contaOrigemId === minhaConta;

    const modalidade =
        t.modalidade && t.modalidade !== "NAO_SE_APLICA"
            ? ` · ${t.modalidade}`
            : "";

    return enviada
        ? {
            titulo: `Transferência enviada${modalidade}`,
            subtitulo: `Para a conta ${t.contaDestinoNumero ?? "Não disponível"}`,
            entrada: false,
            simbolo: "↗"
        }
        : {
            titulo: `Transferência recebida${modalidade}`,
            subtitulo: `Da conta ${t.contaOrigemNumero ?? "Não disponível"}`,
            entrada: true,
            simbolo: "↙"
        };
}

function itemMovimentacao(t) {
    const info = descreverMovimentacao(t);
    const status = formatar.status[t.status] || formatar.status.PENDENTE;
    const naoMovimentou = t.status === "SUSPEITA" || t.status === "PENDENTE";

    const classeValor = naoMovimentou
        ? "movimentacao__valor--bloqueada"
        : info.entrada ? "movimentacao__valor--entrada" : "";
    const sinal = info.entrada ? "+ " : "− ";
    const subtitulo = info.subtitulo ? `${escaparHtml(info.subtitulo)} · ` : "";

    return `
        <li class="movimentacao">
            <span class="movimentacao__icone movimentacao__icone--${info.entrada ? "entrada" : "saida"}" aria-hidden="true">${info.simbolo}</span>
            <div>
                <span class="movimentacao__titulo">${escaparHtml(info.titulo)}</span>
                <span class="movimentacao__data">${subtitulo}${formatar.dataRelativa(t.dataHora)}</span>
            </div>
            <div class="movimentacao__valores">
                <span class="movimentacao__valor ${classeValor}">${sinal}${formatar.moeda(t.valor)}</span>
                <span class="selo selo--${status.classe}">${status.texto}</span>
            </div>
        </li>`;
}

/* ---------- Modal ---------- */

function abrirModal(titulo, conteudo) {
    el("modal-titulo").textContent = titulo;
    el("modal-corpo").innerHTML = conteudo;
    el("modal").classList.remove("escondido");
    document.body.style.overflow = "hidden";
    el("modal-corpo").querySelector("input, select, button")?.focus();
}

function fecharModal() {
    el("modal").classList.add("escondido");
    document.body.style.overflow = "";
}

/* ---------- Abertura de conta ---------- */

function abrirCadastro() {
    const hoje = new Date().toISOString().split("T")[0];

    abrirModal("Abrir minha conta", `
        <form class="formulario" id="form-cliente" novalidate>
            <span class="formulario__passo">Passo 1 de 2 · Seus dados</span>
            <label class="campo">
                <span>Nome completo</span>
                <input type="text" name="nome" autocomplete="name" required>
            </label>
            <label class="campo">
                <span>CPF</span>
                <input type="text" name="cpf" inputmode="numeric" maxlength="14" placeholder="000.000.000-00" required>
            </label>
            <label class="campo">
                <span>E-mail</span>
                <input type="email" name="email" autocomplete="email" required>
            </label>
            <label class="campo">
                <span>Data de nascimento</span>
                <input type="date" name="dataNascimento" max="${hoje}" required>
            </label>
            <button class="botao botao--primario" type="submit">Continuar</button>
        </form>`);

    const form = el("form-cliente");
    form.cpf.addEventListener("input", () => {
        const d = form.cpf.value.replace(/\D/g, "").slice(0, 11);
        form.cpf.value = d
            .replace(/^(\d{3})(\d)/, "$1.$2")
            .replace(/^(\d{3})\.(\d{3})(\d)/, "$1.$2.$3")
            .replace(/\.(\d{3})(\d)/, ".$1-$2");
    });

    form.addEventListener("submit", async (evento) => {
        evento.preventDefault();
        const dados = {
            nome: form.nome.value.trim(),
            cpf: form.cpf.value.replace(/\D/g, ""),
            email: form.email.value.trim(),
            dataNascimento: form.dataNascimento.value || null
        };

        try {
            const cliente = await comBotaoCarregando(form.querySelector("button"), "Salvando...",
                () => api.criarCliente(dados));
            escolherTipoConta(cliente);
        } catch (erro) {
            avisarErro(erro);
        }
    });
}

function escolherTipoConta(cliente) {
    abrirModal("Abrir minha conta", `
        <form class="formulario" id="form-conta">
            <span class="formulario__passo">Passo 2 de 2 · Tipo de conta</span>
            <p>Tudo certo, ${escaparHtml(formatar.primeiroNome(cliente.nome))}! Agora escolha o tipo da sua conta.</p>
            <div class="opcoes">
                <label class="opcao">
                    <input type="radio" name="tipo" value="CORRENTE" checked>
                    <span><strong>Corrente</strong><small>Com limite de cheque especial</small></span>
                </label>
                <label class="opcao">
                    <input type="radio" name="tipo" value="POUPANCA">
                    <span><strong>Poupança</strong><small>Sem cheque especial</small></span>
                </label>
            </div>
            <button class="botao botao--primario" type="submit">Abrir conta</button>
        </form>`);

    const form = el("form-conta");
    form.addEventListener("submit", async (evento) => {
        evento.preventDefault();
        try {
            const conta = await comBotaoCarregando(form.querySelector("button"), "Abrindo conta...",
                () => api.criarConta({ clienteId: cliente.id, tipo: form.tipo.value }));
            contaCriada(conta);
        } catch (erro) {
            avisarErro(erro);
        }
    });
}

function contaCriada(conta) {
    abrirModal("Conta aberta", `
        <div class="resultado resultado--aprovada">
            <span class="resultado__icone" aria-hidden="true">✓</span>

            <h3>Bem-vinda ao Banco Elas!</h3>

            <p>Guarde o número da sua conta: é com ele que você acessa o painel.</p>

            <dl class="resultado__detalhes">
                <div>
                    <dt>Número da conta</dt>
                    <dd>${escaparHtml(conta.numeroConta)}</dd>
                </div>

                <div>
                    <dt>Tipo</dt>
                    <dd>${formatar.tipoConta(conta.tipo)}</dd>
                </div>
            </dl>

            <button
                class="botao botao--primario botao--largo"
                type="button"
                id="botao-acessar-nova">
                Acessar minha conta
            </button>
        </div>`);

    el("botao-acessar-nova").addEventListener("click", async () => {
        fecharModal();

        try {
            await entrar(conta.id);
        } catch (erro) {
            avisarErro(erro);
        }
    });
}
/* ---------- Operações ---------- */

const TITULOS_OPERACAO = {
    TRANSFERENCIA: "Transferir",
    DEPOSITO: "Depositar",
    SAQUE: "Sacar"
};

function abrirOperacao(tipo) {
    const disponivel = Number(estado.conta.saldo) + Number(estado.conta.limiteChequeEspecial);
    const opcoesCategoria = Object.entries(formatar.categorias)
        .filter(([chave]) => !["DEPOSITO", "SALARIO", "NAO_IDENTIFICADA"].includes(chave))
        .map(([chave, texto]) => `<option value="${chave}">${texto}</option>`)
        .join("");

    const campoDestino = tipo === "TRANSFERENCIA" ? `
    <label class="campo">
        <span>Número da conta de destino</span>
        <input
            type="text"
            name="destino"
            inputmode="numeric"
            placeholder="Ex.: 99000002"
            minlength="8"
            maxlength="8"
            pattern="[0-9]{8}"
            autocomplete="off"
            required
        >
    </label>` : "";

    const campoModalidade = tipo === "TRANSFERENCIA" ? `
        <div class="campo">
            <span>Modalidade</span>
            <div class="opcoes">
                <label class="opcao">
                    <input type="radio" name="modalidade" value="PIX" checked>
                    <span><strong>Pix</strong><small>Na hora, 24h por dia</small></span>
                </label>
                <label class="opcao">
                    <input type="radio" name="modalidade" value="TED">
                    <span><strong>TED</strong><small>Em dias úteis</small></span>
                </label>
            </div>
        </div>` : "";

    const campoCategoria = tipo !== "DEPOSITO" ? `
        <label class="campo">
            <span>Categoria</span>
            <select name="categoria">
                <option value="">Selecione (opcional)</option>
                ${opcoesCategoria}
            </select>
        </label>` : "";

    const ajudaValor = tipo === "DEPOSITO"
        ? "O valor será creditado nesta conta."
        : `Disponível para uso: ${formatar.moeda(disponivel)}`;

    abrirModal(TITULOS_OPERACAO[tipo], `
        <form class="formulario" id="form-operacao" novalidate>
            ${campoDestino}
            <label class="campo">
                <span>Valor (R$)</span>
                <input type="text" name="valor" inputmode="numeric" autocomplete="off" placeholder="0,00" required>
                <span class="campo__ajuda">${ajudaValor}</span>
            </label>
            ${campoModalidade}
            ${campoCategoria}
            <div class="formulario__acoes">
                <button class="botao botao--contorno" type="button" data-fechar>Cancelar</button>
                <button class="botao botao--primario" type="submit">Confirmar</button>
            </div>
        </form>`);

    const form = el("form-operacao");
    form.querySelector("[data-fechar]").addEventListener("click", fecharModal);
    form.valor.addEventListener("input", () => {
        form.valor.value = formatar.mascaraMoeda(form.valor.value);
    });

    form.addEventListener("submit", async (evento) => {
        evento.preventDefault();

        const botao = form.querySelector("button[type=submit]");

        const textoCarregando = tipo === "TRANSFERENCIA"
            ? "Analisando risco..."
            : "Processando...";

        const numeroDestino = tipo === "TRANSFERENCIA"
            ? form.destino.value.trim()
            : null;

        try {
            const transacao = await comBotaoCarregando(
                botao,
                textoCarregando,
                async () => {
                    const dados = await montarTransacao(tipo, form);

                    return api.realizarTransacao(dados);
                }
            );

            mostrarResultado(transacao, numeroDestino);

            await recarregarConta();
            await carregarMovimentacoes();

        } catch (erro) {
            avisarErro(erro);
        }
    });
}

async function montarTransacao(tipo, form) {
    const minhaConta = estado.conta.id;
    const valor = formatar.valorDigitado(form.valor.value);
    const categoria = form.categoria?.value || null;

    if (tipo === "DEPOSITO") {
        return {
            tipo,
            contaDestinoId: minhaConta,
            valor,
            modalidade: "NAO_SE_APLICA",
            categoria: "DEPOSITO"
        };
    }

    if (tipo === "SAQUE") {
        return {
            tipo,
            contaOrigemId: minhaConta,
            valor,
            modalidade: "NAO_SE_APLICA",
            categoria
        };
    }

    const numeroDestino = form.destino.value.trim();

    if (!/^[0-9]{8}$/.test(numeroDestino)) {
        throw new Error(
            "Informe um número de conta válido, com 8 dígitos."
        );
    }

    const contaDestino = await api.buscarContaPorNumero(numeroDestino);

    if (contaDestino.id === minhaConta) {
        throw new Error(
            "Não é possível transferir para a própria conta."
        );
    }

    return {
        tipo,
        contaOrigemId: minhaConta,
        contaDestinoId: contaDestino.id,
        valor,
        modalidade: form.modalidade.value,
        categoria
    };
}

const RESULTADOS = {
    APROVADA: {
        classe: "aprovada",
        icone: "✓",
        titulo: { TRANSFERENCIA: "Transferência realizada", DEPOSITO: "Depósito realizado", SAQUE: "Saque realizado" },
        texto: "A operação foi concluída com sucesso."
    },
    EM_ANALISE: {
        classe: "analise",
        icone: "!",
        titulo: { TRANSFERENCIA: "Transferência realizada, em análise" },
        texto: "O valor já foi enviado, mas a transação foi marcada para revisão pela nossa equipe de segurança."
    },
    SUSPEITA: {
        classe: "suspeita",
        icone: "✕",
        titulo: { TRANSFERENCIA: "Transferência bloqueada" },
        texto: "Nossa análise identificou risco alto de fraude. Por segurança, o valor não saiu da sua conta."
    },
    PENDENTE: {
        classe: "pendente",
        icone: "…",
        titulo: { TRANSFERENCIA: "Transferência pendente" },
        texto: "A análise de risco está indisponível no momento. O valor não saiu da sua conta."
    }
};

function mostrarResultado(t, numeroDestino = null) {
    const r = RESULTADOS[t.status] || RESULTADOS.PENDENTE;
    const titulo = r.titulo[t.tipo] || r.titulo.TRANSFERENCIA;

    const linhas = [];
    if (t.tipo === "TRANSFERENCIA") {
        linhas.push([
            "Número da conta de destino",
            numeroDestino || "Não disponível"
        ]);

        linhas.push([
            "Modalidade",
            t.modalidade === "PIX" ? "Pix" : t.modalidade
        ]);
    }
    if (t.categoria && t.categoria !== "NAO_IDENTIFICADA") {
        linhas.push(["Categoria", formatar.categorias[t.categoria] || t.categoria]);
    }
    if (t.riscoFraude) {
        linhas.push(["Risco de fraude", formatar.risco[t.riscoFraude] || t.riscoFraude]);
        linhas.push(["Probabilidade estimada", formatar.percentual(t.probabilidadeFraude)]);
    }
    linhas.push(["Data", formatar.dataRelativa(t.dataHora)]);
    linhas.push(["Protocolo", t.id]);

    abrirModal("Comprovante", `
        <div class="resultado resultado--${r.classe}">
            <span class="resultado__icone" aria-hidden="true">${r.icone}</span>
            <h3>${titulo}</h3>
            <span class="resultado__valor">${formatar.moeda(t.valor)}</span>
            <p>${r.texto}</p>
            <dl class="resultado__detalhes">
                ${linhas.map(([rotulo, valor]) => `<div><dt>${rotulo}</dt><dd>${escaparHtml(String(valor))}</dd></div>`).join("")}
            </dl>
            <button class="botao botao--primario botao--largo" type="button" data-fechar>Voltar ao início</button>
        </div>`);

    el("modal-corpo").querySelector("[data-fechar]").addEventListener("click", fecharModal);
}

/* ---------- Detalhes do monitoramento ---------- */

const MONITORAMENTO = {
    APROVADA: {
        titulo: "Transações aprovadas",
        vazio: "Nenhuma transação aprovada até agora."
    },
    EM_ANALISE: {
        titulo: "Transações em análise",
        vazio: "Nenhuma transação em análise. Tudo certo por aqui!"
    },
    SUSPEITA: {
        titulo: "Suspeitas bloqueadas",
        vazio: "Nenhuma transação bloqueada. Tudo certo por aqui!"
    }
};

const CRITERIOS_ANALISE = "valor da transação, saldo disponível, horário, modalidade, categoria, " +
    "se a conta de destino é nova para você, há quanto tempo ela foi aberta e " +
    "quantas transações você fez nas últimas 24 horas";

function motivoDaTransacao(t) {
    const probabilidade = formatar.percentual(t.probabilidadeFraude);

    if (t.status === "SUSPEITA") {
        return `Nossa análise de fraude estimou ${probabilidade} de chance de fraude, ` +
            "acima do limite de 80% (risco alto). Por segurança, a transferência foi bloqueada " +
            "e o valor não saiu da sua conta.";
    }
    if (t.status === "EM_ANALISE") {
        return `Nossa análise de fraude estimou ${probabilidade} de chance de fraude, ` +
            "entre 50% e 79% (risco médio). A transferência foi concluída e ficou marcada " +
            "para revisão da equipe de segurança.";
    }
    return null;
}

function detalheTransacao(t) {
    const info = descreverMovimentacao(t);
    const status = formatar.status[t.status] || formatar.status.PENDENTE;
    const motivo = motivoDaTransacao(t);

    const linhas = [];
    if (t.tipo === "TRANSFERENCIA") {

        linhas.push([
            "Número da conta de origem",
            t.contaOrigemNumero ?? "Não disponível"
        ]);

        linhas.push([
            "Número da conta de destino",
            t.contaDestinoNumero ?? "Não disponível"
        ]);

        linhas.push([
            "Modalidade",
            t.modalidade === "PIX" ? "Pix" : t.modalidade
        ]);
    }
    if (t.categoria && t.categoria !== "NAO_IDENTIFICADA") {
        linhas.push(["Categoria", formatar.categorias[t.categoria] || t.categoria]);
    }
    if (t.riscoFraude) {
        linhas.push(["Risco de fraude", formatar.risco[t.riscoFraude] || t.riscoFraude]);
        linhas.push(["Probabilidade estimada", formatar.percentual(t.probabilidadeFraude)]);
    }
    linhas.push(["Data", formatar.dataRelativa(t.dataHora)]);
    linhas.push(["Protocolo", t.id]);

    const blocoMotivo = motivo ? `
        <div class="detalhe__motivo detalhe__motivo--${status.classe}">
            <strong>Motivo</strong>
            <p>${escaparHtml(motivo)}</p>
            <small>A análise considera critérios como ${CRITERIOS_ANALISE}.</small>
        </div>` : "";

    return `
        <li class="detalhe">
            <div class="detalhe__topo">
                <span class="detalhe__titulo">${escaparHtml(info.titulo)}</span>
                <span class="selo selo--${status.classe}">${status.texto}</span>
            </div>
            <span class="detalhe__valor">${formatar.moeda(t.valor)}</span>
            <dl class="resultado__detalhes">
                ${linhas.map(([rotulo, valor]) => `<div><dt>${rotulo}</dt><dd>${escaparHtml(String(valor))}</dd></div>`).join("")}
            </dl>
            ${blocoMotivo}
        </li>`;
}

function renderizarMonitoramento() {
    const statusFiltro = estado.filtroMonitoramento;
    const painel = el("monitoramento-detalhes");
    document.querySelector(".painel").classList.toggle("painel--detalhes", Boolean(statusFiltro));

    document.querySelectorAll(".indicador[data-status]").forEach((botao) => {
        const ativo = botao.dataset.status === statusFiltro;
        botao.classList.toggle("indicador--ativo", ativo);
        botao.setAttribute("aria-pressed", String(ativo));
    });

    if (!statusFiltro) {
        painel.classList.add("escondido");
        return;
    }

    const config = MONITORAMENTO[statusFiltro];
    const transacoes = (estado.extrato || []).filter((t) => t.status === statusFiltro);

    el("monitoramento-titulo").textContent = config.titulo;
    el("monitoramento-lista").innerHTML = !estado.extrato
        ? `<p class="lista-vazia">Não foi possível carregar as transações agora.</p>`
        : transacoes.length
            ? `<ul class="lista-detalhes">${transacoes.map(detalheTransacao).join("")}</ul>`
            : `<p class="lista-vazia">${config.vazio}</p>`;

    painel.classList.remove("escondido");
}

function alternarMonitoramento(statusFiltro) {
    estado.filtroMonitoramento = estado.filtroMonitoramento === statusFiltro ? null : statusFiltro;
    renderizarMonitoramento();
}

/* ---------- Eventos ---------- */

el("form-acesso").addEventListener("submit", async (evento) => {

    evento.preventDefault();

    const numeroConta = el("acesso-conta").value.trim();

    if (!/^[0-9]{8}$/.test(numeroConta)) {
        avisar("Informe um número de conta válido, com 8 dígitos.");
        return;
    }

    try {

        await comBotaoCarregando(
            evento.submitter ||
            evento.target.querySelector("button[type=submit]"),
            "Entrando...",
            () => entrarPorNumero(numeroConta)
        );

    } catch (erro) {
        avisarErro(erro);
    }
});

el("botao-abrir-conta").addEventListener("click", abrirCadastro);
el("botao-sair").addEventListener("click", sair);
el("botao-fechar-modal").addEventListener("click", fecharModal);

el("modal").addEventListener("click", (evento) => {
    if (evento.target === el("modal")) fecharModal();
});

document.addEventListener("keydown", (evento) => {
    if (evento.key === "Escape") fecharModal();
});

document.querySelectorAll(".indicador[data-status]").forEach((botao) => {
    botao.addEventListener("click", () => alternarMonitoramento(botao.dataset.status));
});

el("monitoramento-fechar").addEventListener("click", () => alternarMonitoramento(estado.filtroMonitoramento));

document.querySelectorAll("[data-operacao]").forEach((botao) => {
    botao.addEventListener("click", () => abrirOperacao(botao.dataset.operacao));
});

el("botao-ocultar-saldo").addEventListener("click", () => {
    const oculto = localStorage.getItem(CHAVE_SALDO_OCULTO) === "sim";
    localStorage.setItem(CHAVE_SALDO_OCULTO, oculto ? "nao" : "sim");
    aplicarSaldoOculto();
});

el("botao-atualizar").addEventListener("click", async () => {
    try {
        await recarregarConta();
        await carregarMovimentacoes();
    } catch (erro) {
        avisarErro(erro);
    }
});

/* ---------- Início ---------- */

(async function iniciar() {
    const contaSalva = localStorage.getItem(CHAVE_CONTA);
    if (!contaSalva) {
        mostrarTela("acesso");
        return;
    }
    try {
        await entrar(contaSalva);
    } catch {
        localStorage.removeItem(CHAVE_CONTA);
        mostrarTela("acesso");
    }
})();
