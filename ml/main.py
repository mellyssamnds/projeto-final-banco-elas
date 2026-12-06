# Aqui sera  responsavel por criar a API em Python usando FastAPI.


from pathlib import Path

import joblib
import pandas as pd
from fastapi import FastAPI, HTTPException

app = FastAPI(title="API de Detecção de Fraudes - Banco Elas")

# Carregar os arquivos do modelo
PASTA = Path(__file__).parent

modelo = joblib.load(PASTA / "modelo_fraude.joblib")
colunas = joblib.load(PASTA / "colunas.joblib")


def prever(transacao: dict) -> dict:

    df = pd.DataFrame([transacao])

    # Padronização dos dados
    df["modalidade"] = df["modalidade"].astype(str).str.strip().str.lower()

    df["categoria"] = df["categoria"].fillna("nao_identificada")

    df["destino_novo"] = (
        df["destino_novo"]
        .astype(str)
        .str.strip()
        .str.lower()
        .replace("não", "nao")
    )

    # Engenharia de atributos
    data = pd.to_datetime(df["data_hora"], errors="coerce")

    if data.isna().any():
        raise ValueError("Data ou hora da transação inválida.")

    df["hora_do_dia"] = data.dt.hour

    # Tratar conta de destino sem idade informada
    df["idade_conta_destino_dias"] = (
        df["idade_conta_destino_dias"].fillna(-1)
    )

    # Transformar categorias em colunas numéricas
    X = pd.get_dummies(df, dtype=int).reindex(
        columns=colunas,
        fill_value=0
    )

    # Calcular probabilidade de fraude
    prob = float(modelo.predict_proba(X)[0, 1])

    return {
        "suspeita": prob >= 0.5,
        "probabilidade": round(prob, 3)
    }


@app.get("/")
def inicio():
    return {"mensagem": "API de deteccao de fraudes funcionando!"}

@app.get("/health")
def health():
    return {"status": "ok", "modelo_carregado": modelo is not None}


@app.post("/analisar-fraude")
@app.post("/predict")
def analisar_fraude(dados: dict):

    campos_obrigatorios = [
        "data_hora",
        "idade_cliente",
        "tipo_conta",
        "tipo_transacao",
        "modalidade",
        "categoria",
        "valor",
        "saldo_antes",
        "destino_novo",
        "idade_conta_destino_dias",
        "transacoes_24h"
    ]

    faltando = [campo for campo in campos_obrigatorios if campo not in dados]

    if faltando:
        raise HTTPException(
            status_code=400,
            detail=f"Campos obrigatorios ausentes: {faltando}"
        )

    categorias_validas = [
        "contas", "deposito", "educacao", "familia",
        "lazer", "mercado", "outros", "salario",
        "saude", "transporte", "nao_identificada"
    ]

    categoria = str(dados["categoria"]).strip().lower()

    if categoria not in categorias_validas:
        raise HTTPException(
            status_code=400,
            detail="Categoria de transacao invalida."
        )

    dados["categoria"] = categoria

    campos_validos = {
        "tipo_conta": ["corrente", "poupanca"],
        "tipo_transacao": ["deposito", "saque", "transferencia"],
        "modalidade": ["pix", "ted", "nao_se_aplica"],
        "destino_novo": ["sim", "nao"]
    }

    for campo, valores in campos_validos.items():
        valor = str(dados[campo]).strip().lower()

        if valor == "não":
            valor = "nao"

        if valor not in valores:
            raise HTTPException(
                status_code=400,
                detail=f"Valor invalido para {campo}."
            )

        dados[campo] = valor

    try:
        resultado = prever(dados)
        return resultado

    except (ValueError, TypeError) as erro:
        raise HTTPException(status_code=400, detail=str(erro))

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Erro interno ao analisar a transacao."
        )
