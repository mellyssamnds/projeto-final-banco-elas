const API_URL = [
    "localhost",
    "127.0.0.1",
    "0.0.0.0"
].includes(location.hostname)
    ? "http://localhost:8080"
    : "https://banco-elas-api.onrender.com";

class ErroApi extends Error {
    constructor(mensagem, status, detalhes = []) {
        super(mensagem);
        this.status = status;
        this.detalhes = detalhes;
    }
}

async function requisitar(caminho, opcoes = {}) {
    let resposta;

    try {
        const headers = new Headers(opcoes.headers || {});

        if (opcoes.body != null && !headers.has("Content-Type")) {
            headers.set("Content-Type", "application/json");
        }

        resposta = await fetch(API_URL + caminho, {
            ...opcoes,
            headers
        });
    } catch {
        throw new ErroApi("Não foi possível conectar ao servidor. Verifique se a API está em execução.", 0);
    }

    const texto = await resposta.text();
    const corpo = texto ? JSON.parse(texto) : null;

    if (!resposta.ok) {
        const semServico = resposta.status === 404 || resposta.status === 405;
        const mensagem = corpo?.mensagem || (semServico
            ? "Este serviço ainda não está disponível."
            : "Não foi possível concluir a operação.");
        throw new ErroApi(mensagem, resposta.status, corpo?.detalhes || []);
    }

    return corpo;
}

function enviar(caminho, dados) {
    return requisitar(caminho, { method: "POST", body: JSON.stringify(dados) });
}

const api = {
    criarCliente: (dados) => enviar("/clientes", dados),
    buscarCliente: (id) => requisitar(`/clientes/${id}`),

    criarConta: (dados) => enviar("/contas", dados),
    buscarConta: (id) => requisitar(`/contas/${id}`),
    buscarContaPorNumero: (numeroConta) =>
        requisitar(
            `/contas/numero/${encodeURIComponent(numeroConta)}`
        ),

    realizarTransacao: (dados) => enviar("/transacoes", dados),
    listarExtrato: (contaId) => requisitar(`/contas/${contaId}/transacoes`),
    buscarResumo: (contaId) => requisitar(`/contas/${contaId}/resumo`),

    conversar: (dados) => enviar("/api/chat", dados)
};
