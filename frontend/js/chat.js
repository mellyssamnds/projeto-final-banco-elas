const CHAVE_CONVERSA = "bancoElas.conversa";

const chat = {
    janela: document.getElementById("chat"),
    botao: document.getElementById("chat-botao"),
    mensagens: document.getElementById("chat-mensagens"),
    sugestoes: document.getElementById("chat-sugestoes"),
    formulario: document.getElementById("chat-formulario"),
    entrada: document.getElementById("chat-entrada")
};

function idConversa() {
    let id = sessionStorage.getItem(CHAVE_CONVERSA);
    if (!id) {
        id = crypto.randomUUID ? crypto.randomUUID() : String(Date.now());
        sessionStorage.setItem(CHAVE_CONVERSA, id);
    }
    return id;
}

function formatarResposta(texto) {
    return escaparHtml(texto)
        .replace(/[ \t]+$/gm, "")
        .replace(/\n{3,}/g, "\n\n")
        .replace(/^[-*] /gm, "• ")
        .replace(/\*\*(.+?)\*\*/g, "<strong>$1</strong>");
}

function adicionarMensagem(texto, autora) {
    const balao = document.createElement("div");
    balao.className = `mensagem mensagem--${autora}`;
    if (autora === "elas") {
        balao.innerHTML = formatarResposta(texto);
    } else {
        balao.textContent = texto;
    }
    return anexarMensagem(balao, autora);
}

// A Elisa aparece com avatar ao lado do balão; a usuária só com o balão
function anexarMensagem(balao, autora) {
    let elemento = balao;
    if (autora === "elas") {
        elemento = document.createElement("div");
        elemento.className = "mensagem-linha";
        elemento.innerHTML = `<img class="avatar-elisa avatar-elisa--pequeno" src="img/elisa.svg" alt="" width="28" height="28">`;
        elemento.appendChild(balao);
    }
    chat.mensagens.appendChild(elemento);
    chat.mensagens.scrollTop = chat.mensagens.scrollHeight;
    return elemento;
}

function mostrarDigitando() {
    const balao = document.createElement("div");
    balao.className = "mensagem mensagem--elas";
    balao.setAttribute("role", "status");
    balao.innerHTML = `<span class="so-leitor">Elisa está digitando</span>` +
        `<span class="digitando" aria-hidden="true"><span></span><span></span><span></span></span>`;
    return anexarMensagem(balao, "elas");
}

function abrirChat() {
    chat.janela.classList.remove("escondido");
    chat.botao.classList.add("escondido");
    chat.botao.setAttribute("aria-expanded", "true");

    if (!chat.mensagens.children.length) {
        adicionarMensagem(
            "Oi! Eu sou a Elisa, a assistente virtual do Banco Elas. Posso consultar seu saldo, suas últimas movimentações e tirar dúvidas sobre a análise de segurança das transferências.",
            "elas"
        );
    }
    chat.entrada.focus();
}

function fecharChat() {
    chat.janela.classList.add("escondido");
    chat.botao.setAttribute("aria-expanded", "false");
    if (!document.getElementById("tela-painel").classList.contains("escondido")) {
        chat.botao.classList.remove("escondido");
    }
}

async function enviarMensagem(texto) {
    const mensagem = texto.trim();
    if (!mensagem) return;

    adicionarMensagem(mensagem, "usuaria");
    chat.entrada.value = "";
    chat.sugestoes.classList.add("escondido");

    const digitando = mostrarDigitando();
    chat.entrada.disabled = true;

    try {
        const resposta = await api.conversar({ conversationId: idConversa(), message: mensagem });
        digitando.remove();
        adicionarMensagem(resposta.response, "elas");
    } catch (erro) {
        digitando.remove();
        const texto = erro.status === 404
            ? "A assistente ainda não está disponível. Tente novamente mais tarde."
            : erro.message;
        adicionarMensagem(texto, "elas");
    } finally {
        chat.entrada.disabled = false;
        chat.entrada.focus();
    }
}

chat.botao.addEventListener("click", abrirChat);
document.getElementById("chat-fechar").addEventListener("click", fecharChat);

chat.formulario.addEventListener("submit", (evento) => {
    evento.preventDefault();
    enviarMensagem(chat.entrada.value);
});

chat.sugestoes.querySelectorAll(".sugestao").forEach((botao) => {
    botao.addEventListener("click", () => enviarMensagem(botao.textContent));
});
