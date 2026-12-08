# Detector de Fraudes – Banco Elas

API de detecção de fraudes em transações bancárias, desenvolvida em Python com FastAPI e Scikit-learn.

Projeto Final — Equipe 4 | ElasTech | SoulCode Academy | PagBank.

## Arquivos

- `main.py`: código da API.
- `modelo_fraude.joblib`: modelo de Machine Learning treinado.
- `colunas.joblib`: colunas utilizadas pelo modelo.
- `projeto_03_sistema_deteccao_fraude.ipynb`: notebook de desenvolvimento e treinamento.
- `transacoes_equipe_09.csv`: conjunto de dados utilizado no projeto.
- `requirements.txt`: dependências necessárias à execução da API.
- `.python-version`: versão de referência do Python.

## Requisitos

- Python 3.11.5.
- Dependências especificadas no arquivo `requirements.txt`.

O ambiente foi validado localmente com Scikit-learn 1.6.1, preservando a compatibilidade com o modelo treinado.

## Instalação

Dentro da pasta `ml`, crie um ambiente virtual:

```bash
python -m venv .venv
```

Ative o ambiente virtual.

Windows (PowerShell):

```powershell
.\.venv\Scripts\Activate.ps1
```

Linux:

```bash
source .venv/bin/activate
```

Instale as dependências:

```bash
python -m pip install -r requirements.txt
```

Verifique a consistência das dependências:

```bash
python -m pip check
```

## Executar a API

Dentro da pasta `ml`, com o ambiente virtual ativo, execute:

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
- `POST /analisar-fraude`: endpoint alternativo para análise de fraude.

## Deploy no Render

Criar um serviço do tipo Web Service, conectado ao repositório do projeto.

Configuração proposta:

| Parâmetro | Valor |
|---|---|
| Language / Runtime | Python |
| Branch | main |
| Root Directory | ml |
| Build Command | pip install -r requirements.txt |
| Start Command | python -m uvicorn main:app --host 0.0.0.0 --port $PORT |
| Health Check Path | /health |
| Python Version | 3.11.5 |

A versão do Python está indicada no arquivo `.python-version` e deverá ser confirmada no ambiente do Render.

Após o deploy, verificar os endpoints `/health`, `/docs` e `/predict`.

## Integração com o backend Java

O backend Spring Boot utiliza a variável de ambiente `ML_API_URL` para localizar a API de detecção de fraudes.

Execução local:

```properties
ML_API_URL=http://localhost:8000
```

Execução no Render:

```properties
ML_API_URL=https://<nome-do-servico-ml>.onrender.com
```

Substituir o endereço de exemplo pela URL efetivamente disponibilizada pelo Render.

O backend realiza as requisições de análise de fraude por meio do endpoint `POST /predict`.

## Evidências de validação

Testes realizados em 08/12/2026, utilizando um ambiente virtual limpo no Windows:

| Cenário | Resultado |
|---|---|
| Instalação das dependências | Sucesso |
| Verificação com pip check | Sem conflitos |
| Carregamento do modelo | Sucesso |
| Inicialização do Uvicorn | Sucesso |
| GET /health | Modelo carregado |
| Documentação Swagger | Disponível |
| POST /predict – baixo risco | HTTP 200, suspeita false, probabilidade 0.002 |
| POST /predict – alto risco | HTTP 200, suspeita true, probabilidade 0.947 |

Os resultados das previsões foram consistentes com os testes realizados anteriormente.

A validação no ambiente publicado deverá ser realizada após o deploy.

## Classificação de risco

Conforme as regras de negócio estabelecidas pela equipe, o backend Java utiliza a probabilidade retornada pelo detector para classificar as transferências:

| Risco | Probabilidade | Status | Movimentação financeira |
|---|---|---|---|
| Baixo | Inferior a 50% | APROVADA | Sim |
| Médio | De 50% a menos de 80% | EM_ANALISE | Sim |
| Alto | Igual ou superior a 80% | SUSPEITA | Não |
| Detector indisponível | Não disponível | PENDENTE | Não |

## Limitação conhecida do modelo

A inspeção das folhas da árvore de decisão treinada identificou cinco valores distintos de probabilidade de fraude, considerando o arredondamento utilizado pela API:

- 0%
- 0,2%
- 6,7%
- 94,7%
- 100%

Portanto, o modelo atual não produz probabilidades na faixa de risco médio definida pela equipe.

A regra de negócio correspondente ao status EM_ANALISE foi implementada no backend Java e validada por testes automatizados JUnit, utilizando uma resposta simulada do detector.

A evolução do modelo para contemplar probabilidades intermediárias constitui uma oportunidade de melhoria futura.

O modelo original e seus artefatos foram preservados durante a preparação para o deploy.