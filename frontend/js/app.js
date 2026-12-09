const CHAVE_SALDO_OCULTO = "bancoElas.saldoOculto";

const estado = {
    conta: null,
    cliente: null,
    extrato: null,
    filtroMonitoramento: null
};

const el = (id) => document.getElementById(id);

const CHAVE_TEMA = "bancoElas.tema";

/* ---------- Estados vazios ---------- */

function estadoVazio({ icone: nome, titulo, texto, botao, erro = false }) {
    const acao = botao
        ? `<button class="botao botao--primario" type="button" data-acao="${botao.acao}">${escaparHtml(botao.texto)}</button>`
        : "";
    return `
        <div class="vazio${erro ? " vazio--erro" : ""}">
            <span class="vazio__icone" aria-hidden="true">${icone(nome)}</span>
            <h3>${escaparHtml(titulo)}</h3>
            <p>${escaparHtml(texto)}</p>
            ${acao}
        </div>`;
}

/* ---------- Tema claro/escuro ---------- */

function atualizarBotaoTema() {
    const escuro = document.documentElement.dataset.tema === "escuro";
    el("botao-tema").setAttribute("aria-label", escuro ? "Ativar modo claro" : "Ativar modo escuro");
    el("tema-icone").firstElementChild.setAttribute("href", escuro ? "#i-sol" : "#i-lua");
}

function alternarTema() {
    const novo = document.documentElement.dataset.tema === "escuro" ? "claro" : "escuro";
    document.documentElement.dataset.tema = novo;
    try {
        localStorage.setItem(CHAVE_TEMA, novo);
    } catch { /* sem armazenamento: o tema vale só nesta visita */ }
    atualizarBotaoTema();
}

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

    mostrarTela("painel");
    renderizarCabecalho();
    await carregarMovimentacoes();
}

// Depois do login: abre a primeira conta da cliente (ou o fluxo de abertura, se ainda não tem)
async function iniciarSessao(clienteId) {
    const contas = await api.minhasContas();
    if (!contas.length) {
        const cliente = await api.buscarCliente(clienteId);
        escolherTipoConta(cliente);
        return;
    }
    await entrar(contas[0].id);
}

async function autenticar(email, senha) {
    sessao.limpar();
    const resposta = await api.login({ email, senha });
    sessao.salvar(resposta.token, resposta.clienteId);
    return resposta;
}

function sair() {
    estado.conta = null;
    estado.cliente = null;
    estado.extrato = null;
    estado.filtroMonitoramento = null;
    renderizarMonitoramento();
    sessao.limpar();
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

    el("saudacao-nome").textContent = `Olá, ${cliente.nome}!`;
    el("saudacao-data").textContent = formatar.dataPorExtenso();

    const p = formatar.moedaPartes(saldo);
    el("saldo-valor").innerHTML =
        `<span class="saldo__moeda">${escaparHtml(p.sinal + p.simbolo)}</span>` +
        `<span class="saldo__inteiro">${escaparHtml(p.inteiro)}</span>` +
        `<span class="saldo__centavos">${escaparHtml(p.centavos)}</span>`;

    const itensDetalhe = [["Disponível para uso", formatar.moeda(saldo + limite)]];
    if (limite > 0) itensDetalhe.push(["Limite do cheque especial", formatar.moeda(limite)]);
    el("saldo-detalhe").innerHTML = itensDetalhe
        .map(([rotulo, valor]) => `<div><span>${rotulo}</span><strong>${valor}</strong></div>`)
        .join("");

    const chips = [
        `<span class="chip">${icone("banco")}${escaparHtml(formatar.tipoConta(conta.tipo))}</span>`,
        `<span class="chip">${icone("numero")}Nº ${escaparHtml(conta.numeroConta)}</span>`,
        `<button class="chip chip--botao" type="button" data-copiar="${conta.id}" title="Copiar identificação" aria-label="Copiar identificação ${conta.id}">Identificação ${conta.id}${icone("copiar")}</button>`
    ];
    if (conta.status === "BLOQUEADA") chips.push(`<span class="chip chip--alerta">${icone("bloqueada")}Conta bloqueada</span>`);
    el("saldo-conta").innerHTML = chips.join("");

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
    el("saldo-olho-icone").firstElementChild.setAttribute("href", oculto ? "#i-olho-fechado" : "#i-olho");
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
        renderizarProporcao(resumo.value);
    } else {
        renderizarProporcao(null);
    }

    const lista = el("lista-movimentacoes");
    if (extrato.status === "rejected") {
        estado.extrato = null;
        lista.innerHTML = `<li>${estadoVazio({
            icone: "alerta", erro: true,
            titulo: "Não foi possível carregar o extrato",
            texto: "Verifique sua conexão e tente de novo.",
            botao: { texto: "Tentar novamente", acao: "recarregar" }
        })}</li>`;
        return;
    }

    estado.extrato = extrato.value;
    renderizarMonitoramento();

    lista.innerHTML = extrato.value.length
        ? extrato.value.map(itemMovimentacao).join("")
        : `<li>${estadoVazio({
            icone: "extrato",
            titulo: "Você ainda não tem movimentações",
            texto: "Faça um depósito para começar a usar sua conta.",
            botao: { texto: "Fazer um depósito", acao: "depositar" }
        })}</li>`;
}

// Percentuais inteiros que somam 100 (maior resto), para a legenda não fechar em 99% ou 101%
function percentuaisInteiros(valores) {
    const total = valores.reduce((a, b) => a + b, 0);
    const brutos = valores.map((v) => (v / total) * 100);
    const base = brutos.map(Math.floor);
    let faltam = 100 - base.reduce((a, b) => a + b, 0);
    brutos.map((b, i) => [b - Math.floor(b), i])
        .sort((a, b) => b[0] - a[0])
        .forEach(([, i]) => { if (faltam-- > 0) base[i] += 1; });
    return base;
}

function renderizarProporcao(resumo) {
    const caixa = el("proporcao");
    if (!resumo) {
        caixa.classList.add("escondido");
        return;
    }

    const itens = [
        { chave: "aprovada", rotulo: "aprovadas", singular: "aprovada", total: resumo.aprovadas, cor: "var(--verde)" },
        { chave: "analise", rotulo: "em análise", singular: "em análise", total: resumo.emAnalise, cor: "#F0CF2A" },
        { chave: "suspeita", rotulo: "suspeitas", singular: "suspeita", total: resumo.suspeitas, cor: "#D14B4B" }
    ];
    const soma = itens.reduce((a, i) => a + i.total, 0);
    const barra = el("proporcao-barra");
    const legenda = el("proporcao-legenda");
    const aviso = el("proporcao-aviso");
    caixa.classList.remove("escondido");

    if (soma === 0) {
        barra.innerHTML = "";
        barra.setAttribute("aria-label", "Nenhuma transação analisada ainda");
        legenda.innerHTML = "";
        aviso.textContent = "Quando você fizer transações, a proporção entre aprovadas, em análise e suspeitas aparece aqui.";
        aviso.classList.remove("escondido");
        return;
    }

    aviso.classList.add("escondido");
    const percentuais = percentuaisInteiros(itens.map((i) => i.total));
    itens.forEach((item, i) => { item.percentual = percentuais[i]; });
    const presentes = itens.filter((i) => i.total > 0);

    barra.innerHTML = presentes
        .map((i) => `<span class="proporcao__trecho proporcao__trecho--${i.chave}" style="flex-grow:${i.total}"></span>`)
        .join("");
    barra.setAttribute("aria-label", "Proporção das transações: " + presentes
        .map((i) => `${i.total} ${i.total === 1 ? i.singular : i.rotulo} (${i.percentual}%)`)
        .join(", "));
    legenda.innerHTML = presentes
        .map((i) => `<li style="--cor:${i.cor}"><strong>${i.percentual}%</strong> ${i.rotulo}</li>`)
        .join("");
}

function descreverMovimentacao(t) {
    const minhaConta = estado.conta.id;

    if (t.tipo === "DEPOSITO") {
        return { titulo: "Depósito recebido", entrada: true, simbolo: "+" };
    }
    if (t.tipo === "SAQUE") {
        return { titulo: "Saque", entrada: false, simbolo: "−" };
    }

    const enviada = t.contaOrigemId === minhaConta;
    const modalidade = t.modalidade && t.modalidade !== "NAO_SE_APLICA" ? ` · ${t.modalidade}` : "";
    return enviada
        ? { titulo: `Transferência enviada${modalidade}`, subtitulo: `Para a conta ${t.contaDestinoId}`, entrada: false, simbolo: "↗" }
        : { titulo: `Transferência recebida${modalidade}`, subtitulo: `Da conta ${t.contaOrigemId}`, entrada: true, simbolo: "↙" };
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

    // Mantém o símbolo de sempre; só bloqueada (círculo vermelho) e pendente (relógio) ganham ícone
    const variante = t.status === "SUSPEITA" ? { classe: "bloqueada", conteudo: icone("bloqueada") }
        : t.status === "PENDENTE" ? { classe: "pendente", conteudo: icone("analise") }
        : { classe: info.entrada ? "entrada" : "saida", conteudo: info.simbolo };

    return `
        <li class="movimentacao">
            <span class="movimentacao__icone movimentacao__icone--${variante.classe}" aria-hidden="true">${variante.conteudo}</span>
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
            <label class="campo">
                <span>Senha</span>
                <input type="password" name="senha" autocomplete="new-password" minlength="6" required>
                <span class="campo__ajuda">Mínimo de 6 caracteres. Você vai usá-la para entrar.</span>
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
            dataNascimento: form.dataNascimento.value || null,
            senha: form.senha.value
        };

        try {
            const cliente = await comBotaoCarregando(form.querySelector("button"), "Salvando...",
                async () => {
                    const criado = await api.criarCliente(dados);
                    // Entra automaticamente para poder abrir a conta (as rotas exigem login)
                    await autenticar(dados.email, dados.senha);
                    return criado;
                });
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
            <p>Tudo certo, ${escaparHtml(cliente.nome)}! Agora escolha o tipo da sua conta.</p>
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
            <span class="resultado__icone" aria-hidden="true">${icone("ok")}</span>
            <h3>Bem-vinda ao Banco Elas!</h3>
            <p>Guarde a identificação da sua conta: é com ela que outras pessoas fazem transferências para você. Seu acesso é com e-mail e senha.</p>
            <dl class="resultado__detalhes">
                <div><dt>Identificação</dt><dd>${conta.id}</dd></div>
                <div><dt>Número da conta</dt><dd>${escaparHtml(conta.numeroConta)}</dd></div>
                <div><dt>Tipo</dt><dd>${formatar.tipoConta(conta.tipo)}</dd></div>
            </dl>
            <button class="botao botao--primario botao--largo" type="button" id="botao-acessar-nova">Acessar minha conta</button>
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
            <span>Identificação da conta de destino</span>
            <input type="number" name="destino" min="1" required>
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
        const dados = montarTransacao(tipo, form);

        const botao = form.querySelector("button[type=submit]");
        const textoCarregando = tipo === "TRANSFERENCIA" ? "Analisando risco..." : "Processando...";
        try {
            const transacao = await comBotaoCarregando(botao, textoCarregando, () => api.realizarTransacao(dados));
            mostrarResultado(transacao);
            await recarregarConta();
            await carregarMovimentacoes();
        } catch (erro) {
            avisarErro(erro);
        }
    });
}

function montarTransacao(tipo, form) {
    const minhaConta = estado.conta.id;
    const valor = formatar.valorDigitado(form.valor.value);
    const categoria = form.categoria?.value || null;

    if (tipo === "DEPOSITO") {
        return { tipo, contaDestinoId: minhaConta, valor, modalidade: "NAO_SE_APLICA", categoria: "DEPOSITO" };
    }
    if (tipo === "SAQUE") {
        return { tipo, contaOrigemId: minhaConta, valor, modalidade: "NAO_SE_APLICA", categoria };
    }
    return {
        tipo,
        contaOrigemId: minhaConta,
        contaDestinoId: form.destino.value ? Number(form.destino.value) : null,
        valor,
        modalidade: form.modalidade.value,
        categoria
    };
}

const RESULTADOS = {
    APROVADA: {
        classe: "aprovada",
        icone: "ok",
        titulo: { TRANSFERENCIA: "Transferência realizada", DEPOSITO: "Depósito realizado", SAQUE: "Saque realizado" },
        texto: "A operação foi concluída com sucesso."
    },
    EM_ANALISE: {
        classe: "analise",
        icone: "alerta",
        titulo: { TRANSFERENCIA: "Transferência realizada, em análise" },
        texto: "O valor já foi enviado, mas a transação foi marcada para revisão pela nossa equipe de segurança."
    },
    SUSPEITA: {
        classe: "suspeita",
        icone: "bloqueada",
        titulo: { TRANSFERENCIA: "Transferência bloqueada" },
        texto: "Nossa análise identificou risco alto de fraude. Por segurança, o valor não saiu da sua conta."
    },
    PENDENTE: {
        classe: "pendente",
        icone: "analise",
        titulo: { TRANSFERENCIA: "Transferência pendente" },
        texto: "A análise de risco está indisponível no momento. O valor não saiu da sua conta."
    }
};

function mostrarResultado(t) {
    const r = RESULTADOS[t.status] || RESULTADOS.PENDENTE;
    const titulo = r.titulo[t.tipo] || r.titulo.TRANSFERENCIA;

    const linhas = [];
    if (t.tipo === "TRANSFERENCIA") {
        linhas.push(["Conta de destino", t.contaDestinoId]);
        linhas.push(["Modalidade", t.modalidade === "PIX" ? "Pix" : t.modalidade]);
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
            <span class="resultado__icone" aria-hidden="true">${icone(r.icone)}</span>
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
        vazio: { icone: "aprovada", titulo: "Nada aprovado por enquanto", texto: "Suas transações aprovadas vão aparecer aqui." }
    },
    EM_ANALISE: {
        titulo: "Transações em análise",
        vazio: { icone: "analise", titulo: "Nenhuma transação em análise", texto: "Tudo certo por aqui!" }
    },
    SUSPEITA: {
        titulo: "Suspeitas bloqueadas",
        vazio: { icone: "escudo-ok", titulo: "Nenhuma transação bloqueada", texto: "Tudo certo por aqui!" }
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
        linhas.push(["Conta de origem", t.contaOrigemId]);
        linhas.push(["Conta de destino", t.contaDestinoId]);
        linhas.push(["Modalidade", t.modalidade === "PIX" ? "Pix" : t.modalidade]);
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
        ? estadoVazio({ icone: "alerta", erro: true, titulo: "Não foi possível carregar as transações", texto: "Tente atualizar o extrato em instantes." })
        : transacoes.length
            ? `<ul class="lista-detalhes" tabindex="0" aria-label="Detalhes das transações">${transacoes.map(detalheTransacao).join("")}</ul>`
            : estadoVazio(config.vazio);

    painel.classList.remove("escondido");
}

function alternarMonitoramento(statusFiltro) {
    estado.filtroMonitoramento = estado.filtroMonitoramento === statusFiltro ? null : statusFiltro;
    renderizarMonitoramento();
}

/* ---------- Eventos ---------- */

el("form-acesso").addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const email = el("acesso-email").value.trim();
    const senha = el("acesso-senha").value;
    if (!email || !senha) {
        avisar("Informe seu e-mail e sua senha.");
        return;
    }
    try {
        await comBotaoCarregando(evento.submitter || evento.target.querySelector("button[type=submit]"),
            "Entrando...", async () => {
                const resposta = await autenticar(email, senha);
                await iniciarSessao(resposta.clienteId);
            });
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

el("botao-tema").addEventListener("click", alternarTema);

el("lista-movimentacoes").addEventListener("click", async (evento) => {
    const botao = evento.target.closest("[data-acao]");
    if (!botao) return;
    if (botao.dataset.acao === "depositar") {
        abrirOperacao("DEPOSITO");
        return;
    }
    try {
        await carregarMovimentacoes();
    } catch (erro) {
        avisarErro(erro);
    }
});

el("saldo-conta").addEventListener("click", async (evento) => {
    const botao = evento.target.closest("[data-copiar]");
    if (!botao) return;
    try {
        await navigator.clipboard.writeText(botao.dataset.copiar);
        avisar("Identificação copiada.", { tipo: "sucesso" });
    } catch {
        avisar("Não foi possível copiar. Selecione o número e copie manualmente.");
    }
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

window.addEventListener("sessao-expirada", () => {
    if (!estado.conta) return;
    sair();
    avisar("Sua sessão expirou. Entre novamente.");
});

atualizarBotaoTema();

(async function iniciar() {
    const clienteId = sessao.obterClienteId();
    if (!sessao.obterToken() || !clienteId) {
        mostrarTela("acesso");
        return;
    }
    try {
        await iniciarSessao(clienteId);
    } catch {
        sessao.limpar();
        mostrarTela("acesso");
    }
})();
