const formatoMoeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });

const formatar = {
    moeda(valor) {
        return formatoMoeda.format(Number(valor) || 0);
    },

    // Separa o valor em partes para o cartão de saldo: R$ (pequeno), inteiro (grande) e centavos
    moedaPartes(valor) {
        const partes = formatoMoeda.formatToParts(Number(valor) || 0);
        const pegar = (...tipos) => partes.filter((p) => tipos.includes(p.type)).map((p) => p.value).join("");
        return {
            sinal: pegar("minusSign"),
            simbolo: pegar("currency"),
            inteiro: pegar("integer", "group"),
            centavos: pegar("decimal", "fraction")
        };
    },

    mascaraMoeda(texto) {
        const digitos = String(texto).replace(/\D/g, "").replace(/^0+/, "").slice(0, 11);
        if (!digitos) return "";
        const centavos = Number(digitos);
        return (centavos / 100).toLocaleString("pt-BR", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    },

    valorDigitado(texto) {
        const digitos = String(texto).replace(/\D/g, "");
        return digitos ? Number(digitos) / 100 : null;
    },

    dataRelativa(dataIso) {
        const data = new Date(dataIso);
        const hoje = new Date();
        const ontem = new Date();
        ontem.setDate(hoje.getDate() - 1);

        const hora = data.toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });

        if (data.toDateString() === hoje.toDateString()) return `Hoje, ${hora}`;
        if (data.toDateString() === ontem.toDateString()) return `Ontem, ${hora}`;
        return `${data.toLocaleDateString("pt-BR")}, ${hora}`;
    },

    dataPorExtenso(data = new Date()) {
        const texto = data.toLocaleDateString("pt-BR", { weekday: "long", day: "numeric", month: "long" });
        return texto.charAt(0).toUpperCase() + texto.slice(1);
    },

    percentual(probabilidade) {
        if (probabilidade === null || probabilidade === undefined) return "—";
        return `${Math.round(probabilidade * 100)}%`;
    },

    primeiroNome(nome = "") {
        return nome.trim().split(" ")[0];
    },

    tipoConta(tipo) {
        return tipo === "POUPANCA" ? "Conta poupança" : "Conta corrente";
    },

    status: {
        APROVADA: { texto: "Aprovada", classe: "verde" },
        EM_ANALISE: { texto: "Em análise", classe: "amarelo" },
        SUSPEITA: { texto: "Bloqueada", classe: "vermelho" },
        PENDENTE: { texto: "Pendente", classe: "cinza" }
    },

    risco: {
        BAIXO: "Baixo",
        MEDIO: "Médio",
        ALTO: "Alto"
    },

    categorias: {
        CONTAS: "Contas",
        DEPOSITO: "Depósito",
        EDUCACAO: "Educação",
        FAMILIA: "Família",
        LAZER: "Lazer",
        MERCADO: "Mercado",
        OUTROS: "Outros",
        SALARIO: "Salário",
        SAUDE: "Saúde",
        TRANSPORTE: "Transporte",
        NAO_IDENTIFICADA: "Não identificada"
    }
};

function escaparHtml(texto) {
    const div = document.createElement("div");
    div.textContent = texto ?? "";
    return div.innerHTML;
}
