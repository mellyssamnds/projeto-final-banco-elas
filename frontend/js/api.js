const API_URL = ["localhost", "127.0.0.1"].includes(location.hostname)
    ? "http://localhost:8080"
    : "https://banco-elas-api.onrender.com";

class ErroApi extends Error {
    constructor(mensagem, status, detalhes = []) {
        super(mensagem);
        this.status = status;
        this.detalhes = detalhes;
    }
}

const sessao = {
    obterToken: () => sessionStorage.getItem("bancoElas.token"),
    obterClienteId: () => sessionStorage.getItem("bancoElas.clienteId"),
    salvar(token, clienteId) {
        sessionStorage.setItem("bancoElas.token", token);
        sessionStorage.setItem("bancoElas.clienteId", clienteId);
    },
    limpar() {
        sessionStorage.removeItem("bancoElas.token");
        sessionStorage.removeItem("bancoElas.clienteId");
    }
};

async function requisitar(caminho, opcoes = {}) {
    let resposta;

    const cabecalhos = { "Content-Type": "application/json" };
    const token = sessao.obterToken();
    if (token) cabecalhos.Authorization = `Bearer ${token}`;

    try {
        resposta = await fetch(API_URL + caminho, { ...opcoes, headers: cabecalhos });
    } catch {
        throw new ErroApi("Não foi possível conectar ao servidor. Verifique se a API está em execução.", 0);
    }

    const texto = await resposta.text();
    let corpo = null;
    try {
        corpo = texto ? JSON.parse(texto) : null;
    } catch {
        if (resposta.ok) throw new ErroApi("Resposta inesperada do servidor.", resposta.status);
    }

    // Token ausente, inválido ou expirado (o login também devolve 401 quando a senha está errada)
    if (resposta.status === 401 && token) {
        window.dispatchEvent(new Event("sessao-expirada"));
        throw new ErroApi("Sua sessão expirou. Entre novamente.", 401);
    }

    if (resposta.status === 403) {
        throw new ErroApi("Você não tem permissão para acessar este recurso.", 403);
    }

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
    login: (dados) => enviar("/auth/login", dados),
    minhasContas: () => requisitar("/contas/minhas"),

    criarCliente: (dados) => enviar("/clientes", dados),
    buscarCliente: (id) => requisitar(`/clientes/${id}`),

    criarConta: (dados) => enviar("/contas", dados),
    buscarConta: (id) => requisitar(`/contas/${id}`),

    realizarTransacao: (dados) => enviar("/transacoes", dados),
    listarExtrato: (contaId) => requisitar(`/contas/${contaId}/transacoes`),
    buscarResumo: (contaId) => requisitar(`/contas/${contaId}/resumo`),

    conversar: (dados) => enviar("/api/chat", dados)
};
