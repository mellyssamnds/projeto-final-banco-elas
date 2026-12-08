# Detector de Fraudes – Banco Elas

API de detecção de fraudes em transações bancárias, desenvolvida em Python com FastAPI e Scikit-learn.

## Arquivos

- `main.py`: código da API.
- `modelo_fraude.joblib`: modelo de Machine Learning treinado.
- `colunas.joblib`: colunas utilizadas pelo modelo.
- `projeto_03_sistema_deteccao_fraude.ipynb`: notebook de desenvolvimento e treinamento.
- `transacoes_equipe_09.csv`: conjunto de dados utilizado no projeto.

## Instalação

Instale as dependências:

```bash
pip install fastapi uvicorn joblib pandas scikit-learn
```

## Executar a API

Dentro da pasta `ml`, execute:

```bash
python -m uvicorn main:app --reload
```

## Documentação e testes

Com a API em execução, acesse:

- Documentação Swagger: http://127.0.0.1:8000/docs
- Verificação de funcionamento: http://127.0.0.1:8000/health

## Endpoints

- `GET /`: mensagem de funcionamento.
- `GET /health`: verifica se o modelo foi carregado.
- `POST /predict`: analisa uma transação e retorna a suspeita e a probabilidade de fraude.
