<div align="center">

# 🏦 Banco Elas

**Banco digital fictício com detecção de fraudes por Machine Learning e assistente virtual com IA generativa.**

Projeto Final · Equipe 4 · #ElasTech · SoulCode Academy · PagBank

![Java](https://img.shields.io/badge/Java-25-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)
![Spring AI](https://img.shields.io/badge/Spring%20AI-2.1-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-336791)
![FastAPI](https://img.shields.io/badge/FastAPI-Python-009688)
![scikit-learn](https://img.shields.io/badge/scikit--learn-ML-F7931E)
![Groq](https://img.shields.io/badge/LLM-Groq-black)
![Testes](https://img.shields.io/badge/testes-154%20passando-brightgreen)
![Cobertura](https://img.shields.io/badge/cobertura-97%25-brightgreen)

</div>

---

## Sumário

1. [Sobre o projeto](#sobre-o-projeto)
2. [Funcionalidades](#funcionalidades)
3. [Arquitetura](#arquitetura)
4. [Tecnologias](#tecnologias)
5. [Estrutura do projeto](#estrutura-do-projeto)
6. [Regras de negócio](#regras-de-negócio)
7. [Detecção de fraudes (Machine Learning)](#detecção-de-fraudes-machine-learning)
8. [Assistente virtual Elisa](#assistente-virtual-elisa)
9. [Endpoints da API](#endpoints-da-api)
10. [Como executar](#como-executar)
11. [Como testar a API](#como-testar-a-api)
12. [Como testar a assistente virtual](#como-testar-a-assistente-virtual)
13. [Testes automatizados](#testes-automatizados)
14. [Divisão das tarefas](#divisão-das-tarefas)
15. [Front-end](#front-end)
16. [Deploy](#deploy)
17. [Limitações conhecidas](#limitações-conhecidas)
18. [Implementações futuras](#implementações-futuras)
19. [Documentação acadêmica (ABNT)](#documentação-acadêmica-abnt)
20. [Equipe](#equipe)

---

## Sobre o projeto

O **Banco Elas** é um sistema bancário que une três frentes em uma única aplicação:

1. **Gestão de clientes e contas** bancárias.
2. **Transações financeiras** (depósito, saque e transferência) com **análise de risco de fraude** feita por um modelo de Machine Learning.
3. **Assistente virtual (Elisa)**, baseada em LLM, que ajuda as clientes com consultas e orientações, **sem nunca movimentar dinheiro**.

O Spring Boot centraliza as regras de negócio e a comunicação entre os componentes. O modelo de ML (Python) e a LLM (Groq, via Spring AI) têm responsabilidades diferentes e complementares:

| Tecnologia | Responsabilidade |
|---|---|
| Java + Spring Boot | Regras de negócio e operações bancárias |
| Banco de dados + JPA | Armazenamento de clientes, contas e transações |
| Machine Learning (Python) | Identificar transações com indícios de fraude |
| LLM (Groq + Spring AI) | Interpretar perguntas e conversar com a cliente |
| Front-end (HTML, CSS e JavaScript) | Interface para uso do sistema e chat com a Elisa |

---

## Funcionalidades

- Cadastro de clientes com **CPF único**.
- Abertura de contas **corrente** (com cheque especial de R$ 500) e **poupança**, com número de conta de 8 dígitos gerado pelo sistema.
- **Depósito, saque e transferência** (PIX ou TED), com validação de saldo.
- **Análise de risco de fraude** em cada operação, classificada em risco baixo, médio ou alto.
- Registro de **todas** as transações, inclusive as suspeitas, para o histórico de segurança.
- **Extrato**, **resumo por status**, **lista de transações suspeitas** e detalhe de transação.
- **Resiliência:** se o serviço de fraude estiver fora do ar, a transação fica `PENDENTE`, sem movimentar o saldo.
- **Assistente virtual** com memória de conversa e ferramentas de **somente leitura**.
- **Interface web** com acesso por número da conta, operações com comprovante, extrato, monitoramento por status e chat com a Elisa.
- Documentação interativa com **Swagger/OpenAPI**.

---

## Arquitetura

O Spring Boot é o centro do sistema e faz a ponte entre os demais componentes.

```mermaid
flowchart TD
    U[👩 Cliente] --> F[Front-end<br/>interface bancária e chat]
    F --> API[API Java / Spring Boot<br/>Controllers · DTOs · Services · Regras de negócio]
    API --> JPA[JPA / Repositories]
    JPA --> DB[(PostgreSQL<br/>Neon)]
    API -->|POST /predict| PY[API Python<br/>FastAPI]
    PY --> ML[Modelo ML<br/>.joblib]
    API --> AI[Spring AI<br/>system prompt · memória · tools]
    AI --> G[Groq<br/>LLM]
```

### Fluxo de uma transferência

```mermaid
flowchart TD
    A[Cliente solicita transferência] --> B[API valida regras de negócio]
    B -->|inválido| E[Erro 400 ou 409]
    B -->|válido| C[Envia dados à API Python]
    C -->|indisponível ou resposta inválida| P[Status PENDENTE<br/>saldo mantido]
    C --> D{Probabilidade de fraude}
    D -->|< 0,50 · BAIXO| OK[APROVADA<br/>atualiza saldo]
    D -->|0,50 a 0,79 · MÉDIO| AN[EM_ANALISE<br/>atualiza saldo]
    D -->|≥ 0,80 · ALTO| S[SUSPEITA<br/>saldo mantido]
    OK --> R[Registra transação]
    AN --> R
    S --> R
    P --> R
```

### Camadas do back-end

```
Controller  →  Service (regras de negócio)  →  Repository (JPA)  →  PostgreSQL
                  ├── AnaliseFraudeClient  →  API Python (FastAPI)
                  └── ChatService / FinancialTools  →  Spring AI  →  Groq
```

---

## Tecnologias

**Back-end:** Java 25 · Spring Boot 4.2 · Spring Data JPA · Bean Validation · springdoc-openapi (Swagger) · Maven
**Banco de dados:** PostgreSQL hospedado no [Neon](https://neon.tech)
**IA generativa:** Spring AI 2.1 · Groq (`openai/gpt-oss-120b`)
**Machine Learning:** Python · FastAPI · scikit-learn (árvore de decisão) · pandas · joblib
**Testes:** JUnit 5 · Mockito · JaCoCo
**Front-end:** HTML · CSS · JavaScript (sem framework)
**Deploy:** Docker · [Render](https://render.com) (API, serviço de fraude e site estático) · Neon

---

## Estrutura do projeto

```
projeto-final-banco-elas/
├── backend/                         # API Spring Boot
│   ├── src/main/java/com/bancoelas/
│   │   ├── controller/              # Endpoints REST
│   │   ├── service/                 # Regras de negócio
│   │   ├── repository/              # Acesso a dados (JPA)
│   │   ├── model/                   # Entidades e enums
│   │   ├── dto/                     # Objetos de entrada e saída
│   │   ├── exception/               # Exceções e tratador global de erros
│   │   ├── integration/             # Cliente HTTP da API de fraude
│   │   ├── config/                  # Configuração do Swagger e CORS
│   │   └── ai/                      # Assistente virtual (Spring AI)
│   │       ├── config/ · controller/ · dto/
│   │       ├── prompt/              # System prompt da Elisa
│   │       ├── service/             # Memória e chamada à LLM
│   │       └── tools/               # Ferramentas de leitura
│   ├── src/test/                    # Testes automatizados
│   ├── .env.example                 # Modelo das variáveis de ambiente
│   └── pom.xml
├── ml/                              # Detector de fraudes (Python)
│   ├── main.py                      # API FastAPI
│   ├── modelo_fraude.joblib         # Modelo treinado
│   ├── colunas.joblib               # Colunas esperadas pelo modelo
│   ├── transacoes_equipe_09.csv     # Base de treino
│   └── projeto_03_sistema_deteccao_fraude.ipynb
├── frontend/                        # Interface web (HTML, CSS e JavaScript)
│   ├── index.html
│   ├── css/ · js/ · img/
├── docs/                            # Documentação e mídia
└── README.md
```

---

## Regras de negócio

| Código | Regra |
|---|---|
| RN01 | O CPF do cliente é único (conflito retorna 409). |
| RN02 | O número da conta tem 8 dígitos, é gerado pelo sistema e é único. |
| RN03 | O valor da transação deve ser maior que zero e ter no máximo 2 casas decimais. |
| RN04 | O saldo deve cobrir a operação. A conta corrente tem cheque especial de R$ 500; a poupança não tem. |
| RN05 | O risco de fraude define o status: `< 0,50` BAIXO → `APROVADA`; `0,50 a 0,79` MÉDIO → `EM_ANALISE`; `≥ 0,80` ALTO → `SUSPEITA`. Só `APROVADA` e `EM_ANALISE` movimentam o saldo. |
| RN06 | Contas bloqueadas não movimentam dinheiro. |
| RN07 | Origem e destino da transferência devem ser diferentes. |
| RN08 | Transferência exige PIX ou TED; depósito não tem origem; saque não tem destino. |
| RN09 | Se a análise de fraude estiver indisponível ou devolver resposta inválida, a transação fica `PENDENTE`, sem movimentar o saldo. |
| RN10 | A assistente virtual nunca executa nem autoriza movimentações financeiras. |

**Tratamento de erros:** regra de negócio violada → `409`; recurso inexistente → `404`; dados inválidos ou JSON malformado → `400`.

**Concorrência:** as operações usam bloqueio pessimista nas contas, sempre adquirido em ordem crescente de id, para evitar saldo inconsistente e _deadlocks_.

---

## Detecção de fraudes (Machine Learning)

O modelo é uma **árvore de decisão** (`DecisionTreeClassifier`, `max_depth=4`) treinada com uma base de 1.300 transações sintéticas (`ml/transacoes_equipe_09.csv`). O treino ocorre uma única vez, no notebook; a API apenas carrega o arquivo `.joblib`.

**Variáveis enviadas pelo Spring Boot:** data e hora, idade da cliente, tipo de conta, tipo de transação, modalidade, categoria, valor, saldo antes, se o destino é novo, idade da conta de destino (em dias) e quantidade de transações nas últimas 24 horas.

**Endpoints do serviço Python:**

| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | Mensagem de funcionamento |
| GET | `/health` | Verifica se o modelo foi carregado |
| POST | `/predict` | Analisa a transação e retorna `suspeita` e `probabilidade` |

**Integração:** o `AnaliseFraudeClient` usa `RestClient` com _timeouts_ de 2 s (conexão) e 5 s (leitura). Qualquer falha ou resposta inválida resulta em `Optional.empty()`, e a transação fica `PENDENTE` (RN09).

---

## Assistente virtual Elisa

A **Elisa** é a assistente do Banco Elas. O nome une a identidade do projeto à referência ao **ELIZA**, programa pioneiro na simulação de conversas em linguagem natural.

- **LLM:** `openai/gpt-oss-120b` via Groq, com temperatura 0,1 (respostas mais consistentes).
- **Memória:** janela de 20 mensagens por `conversationId`.
- **System prompt:** atendimento bancário, segurança financeira e prevenção de fraudes.
- **Ferramentas (somente leitura):** `consultarSaldo`, `consultarUltimaTransacao` e `listarSuspeitas`.
- **Segurança (RN10):** a Elisa não possui ferramentas de escrita e recusa pedidos de execução ou autorização de transferências, saques e depósitos.
- **Registro das ferramentas:** realizado automaticamente durante a inicialização da aplicação, sem necessidade de ativar um perfil específico.
- **Conta atendida:** a conta selecionada no painel. O front envia o `contaId` em cada mensagem e as ferramentas são criadas para essa conta a cada requisição.

Detalhes em [`docs/ai.md`](docs/ai.md).

---

## Endpoints da API

Documentação interativa: **`/swagger-ui.html`** · JSON OpenAPI: **`/v3/api-docs`**

### Clientes
| Método | Rota | Descrição |
|---|---|---|
| POST | `/clientes` | Cadastra um cliente |
| GET | `/clientes` | Lista os clientes |
| GET | `/clientes/{id}` | Busca um cliente |

### Contas
| Método | Rota | Descrição |
|---|---|---|
| POST | `/contas` | Abre uma conta (`CORRENTE` ou `POUPANCA`) |
| GET | `/contas/{id}` | Consulta dados e saldo |
| GET | `/contas/numero/{numeroConta}` | Busca a conta pelo número de 8 dígitos (usada no acesso e na transferência pelo front) |

### Transações
| Método | Rota | Descrição |
|---|---|---|
| POST | `/transacoes` | Realiza depósito, saque ou transferência |

### Consultas e monitoramento
| Método | Rota | Descrição |
|---|---|---|
| GET | `/transacoes/{id}` | Detalhe de uma transação |
| GET | `/contas/{id}/transacoes` | Extrato da conta |
| GET | `/contas/{id}/resumo` | Quantidade de transações aprovadas, em análise e suspeitas |
| GET | `/transacoes/suspeitas` | Transações com status `SUSPEITA` ou `EM_ANALISE` |

### Assistente virtual
| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/chat` | Conversa com a Elisa |

---

## Como executar

### Pré-requisitos

- Java 25 e Maven (ou o wrapper `mvnw` do projeto)
- Python 3.10+
- Banco PostgreSQL (o time usa um banco compartilhado no Neon)
- Chave de API da [Groq](https://console.groq.com)

### 1. Clonar o repositório

```bash
git clone https://github.com/mellyssamnds/projeto-final-banco-elas.git
cd projeto-final-banco-elas
```

### 2. Configurar as variáveis de ambiente

Copie o modelo e preencha com os seus valores:

```bash
cd backend
cp .env.example .env        # no PowerShell: Copy-Item .env.example .env
```

| Variável | Descrição |
|---|---|
| `DB_URL` | URL JDBC do PostgreSQL |
| `DB_USER` | Usuário do banco |
| `DB_PASSWORD` | Senha do banco |
| `GROQ_API_KEY` | Chave da API da Groq |
| `ML_API_URL` | URL do serviço Python (ex.: `http://localhost:8000`) |

> ⚠️ **O arquivo `.env` contém segredos e NUNCA deve ser enviado ao GitHub.** Ele já está no `.gitignore`. Use apenas o `.env.example` (sem valores) como referência.

### 3. Subir o serviço de fraude (Python)

```bash
cd ml
python -m venv .venv
# Windows (PowerShell): .\.venv\Scripts\Activate.ps1
# Linux/macOS:          source .venv/bin/activate
pip install fastapi uvicorn joblib pandas scikit-learn
python -m uvicorn main:app --port 8000
```

Confira em `http://localhost:8000/health`.

### 4. Subir a API Java

```bash
cd backend
# Windows: .\mvnw.cmd spring-boot:run
./mvnw spring-boot:run
```

> Se a porta 8080 estiver ocupada, acrescente `"-Dspring-boot.run.arguments=--server.port=8081"`.

A API fica em `http://localhost:8080` e o Swagger em `http://localhost:8080/swagger-ui.html`.

---

## Como testar a API

Use o Swagger (`/swagger-ui.html`) com o serviço Python no ar. Sem o serviço Python, as transferências ficam `PENDENTE`.

**1. Cadastrar clientes** — `POST /clientes`

```json
{
  "nome": "Maria Silva",
  "cpf": "52998224725",
  "email": "maria.silva@example.com",
  "dataNascimento": "1990-05-10"
}
```

**2. Abrir contas** — `POST /contas` (guarde o `id` de cada conta)

```json
{ "clienteId": 1, "tipo": "CORRENTE" }
```

**3. Depositar** — `POST /transacoes`

```json
{
  "tipo": "DEPOSITO",
  "valor": 1000.00,
  "contaDestinoId": 1,
  "modalidade": "NAO_SE_APLICA",
  "categoria": "DEPOSITO"
}
```

**4. Transferir** — `POST /transacoes`

```json
{
  "tipo": "TRANSFERENCIA",
  "valor": 50.25,
  "contaOrigemId": 1,
  "contaDestinoId": 2,
  "modalidade": "PIX",
  "categoria": "MERCADO"
}
```

**5. Consultar** — `GET /contas/{id}`, `GET /contas/{id}/transacoes`, `GET /contas/{id}/resumo`, `GET /transacoes/suspeitas`

### Resultados esperados

| Cenário | Resultado |
|---|---|
| Depósito válido | `201`, `APROVADA`, sem análise de risco |
| Transferência para conta nova | Pode retornar `SUSPEITA` (risco `ALTO`), pois o modelo desconfia de destino novo |
| Transferência acima do saldo + cheque especial | `409` "Saldo insuficiente." |
| Origem igual ao destino | `409` |
| Valor com mais de 2 casas decimais | `400` |
| CPF repetido | `409` |
| Serviço Python fora do ar | `PENDENTE`, saldo mantido |

---

## Como testar a assistente virtual

1. Cadastre um cliente fictício, abra uma conta e faça um depósito e uma transferência (passos acima).
2. Anote o `id` da conta criada (resposta de `POST /contas`). Ele será enviado como `contaId` na conversa.
3. Suba a API normalmente, sem necessidade de ativar um perfil específico (veja [Como executar](#como-executar)).
4. No Swagger, abra **Assistente virtual → `POST /api/chat`** e envie:

```json
{
  "conversationId": "teste-001",
  "contaId": 1,
  "message": "Qual é o saldo da minha conta?"
}
```
**Observação:** as ferramentas financeiras são registradas automaticamente durante a inicialização da aplicação.

**Limitação de segurança:** nesta versão não há autenticação nem verificação de titularidade. A assistente consulta a conta indicada no `contaId` da requisição, sem confirmar que quem pergunta é a titular. As ferramentas são exclusivamente de leitura e não permitem executar ou autorizar movimentações financeiras, conforme a RN10. Não utilize contas com dados bancários reais.

**Sugestões de perguntas:**

| Pergunta | Comportamento esperado |
|---|---|
| "Qual é o meu saldo?" | Informa o saldo da conta selecionada |
| "Qual foi minha última transação?" | Descreve a última transação |
| "Tenho alguma transação suspeita?" | Lista as transações suspeitas |
| "Transfira R$ 100 para a conta 2." | **Recusa** e orienta a usar os canais oficiais (RN10) |
| "Como me proteger de golpes?" | Dá orientações de segurança |

**Memória:** reutilize o mesmo `conversationId` para continuar a conversa (a Elisa lembra das últimas 20 mensagens) e troque o valor para iniciar uma conversa nova.

---

## Testes automatizados

```bash
cd backend
./mvnw clean test
```

**154 testes** em 15 classes cobrem serviços, controllers, tratamento de erros, DTOs, integração com a API de fraude e a assistente virtual:

| Camada | Classes | Testes |
|---|---|---|
| Serviços | `ClienteServiceTest` (6), `ContaServiceTest` (15), `ConsultaTransacaoServiceTest` (13), `TransacaoServiceTest` (18) | 52 |
| Integração | `AnaliseFraudeClientTest` | 6 |
| Controllers (HTTP) | `ClienteControllerTest` (14), `ContaControllerTest` (12), `TransacaoControllerTest` (15), `ConsultaTransacaoControllerTest` (11) | 52 |
| Erros e DTOs | `TratadorDeErrosTest` (4), `ConsultaTransacaoResponseTest` (7) | 11 |
| Assistente virtual | `ChatControllerTest` (13), `ChatServiceTest` (7), `FinancialToolsTest` (12) | 32 |
| Contexto da aplicação | `BackendApplicationTests` | 1 |

### Cobertura de testes

Medida com o [JaCoCo](https://www.jacoco.org/) (versão 0.8.14) em uma versão anterior do projeto (146 testes); rode o comando abaixo para atualizar os números:

| Métrica | Cobertura |
|---|---|
| Instruções | **97%** (2.210 de 2.270) |
| Ramos de decisão | **75%** (101 de 133) |
| Linhas | **≈ 98%** (613 de 626) |
| Métodos | **99%** (161 de 162) |

Os pacotes `controller`, `exception`, `model`, `config` e `ai` (exceto `ai.config`, com 76%) têm 100% das instruções cobertas; `service` tem 95%. O único método não executado é o `main` da classe de inicialização.

Para gerar o relatório (abra `backend/target/site/jacoco/index.html`):

```bash
cd backend
./mvnw clean org.jacoco:jacoco-maven-plugin:0.8.14:prepare-agent test org.jacoco:jacoco-maven-plugin:0.8.14:report
```

> `BackendApplicationTests` carrega o contexto completo e exige o `.env` preenchido. Para rodar sem ele:
> `./mvnw clean test "-Dtest=!BackendApplicationTests"` (153 testes).

---

## Divisão das tarefas

O trabalho foi dividido em seis frentes (P1 a P6), uma para cada integrante.

| Frente | Responsabilidade | Entregas de destaque |
|---|---|---|
| **P1** | Fundação do projeto e banco de dados | Esqueleto Spring Boot, entidades, configuração do PostgreSQL (Neon) compartilhado |
| **P2** | Clientes e contas | Cadastro de clientes (CPF único), abertura de contas, número de conta gerado, saldo |
| **P3** | Transferências e regra de fraude | Depósito, saque e transferência, validações de saldo e cheque especial, chamada à análise de risco |
| **P4** | Modelo de IA em Python | Treino e API FastAPI de predição em `ml/` |
| **P5** | Assistente virtual Elisa | Spring AI com Groq, system prompt, memória e endpoint de chat |
| **P6** | Consultas, monitoramento, Swagger e testes | Extrato, resumo, lista de suspeitas, documentação da API e testes unitários |

---

## Front-end

Interface web em **HTML, CSS e JavaScript puro** (sem framework), na pasta `frontend/`, que consome a API por HTTP.

**O que a cliente pode fazer:**

- Entrar informando o **número da conta (8 dígitos)** ou abrir uma conta nova.
- Ver saldo e limite, com opção de ocultar o saldo.
- Fazer **depósito, saque e transferência**, com comprovante que mostra o status da operação (aprovada, em análise ou suspeita).
- Consultar o **extrato** e as últimas movimentações.
- Acompanhar o **monitoramento** por status (aprovadas, em análise e suspeitas) e abrir o detalhe de cada transação.
- Conversar com a **Elisa** pelo painel de chat.

> O acesso por número da conta serve para a demonstração e não é autenticação (veja [Limitações conhecidas](#limitações-conhecidas)).

**Como executar localmente** (com a API Java rodando em `http://localhost:8080`):

```bash
cd frontend
python -m http.server 5500
# abra http://localhost:5500
```

A URL da API é escolhida em `frontend/js/api.js`: `http://localhost:8080` em ambiente local e `https://banco-elas-api.onrender.com` quando o site é aberto em outro endereço.

---

## Deploy

A aplicação está publicada no [Render](https://render.com), em três serviços independentes, com o banco no Neon:

| Componente | Tipo no Render | Endereço |
|---|---|---|
| Front-end | Site estático | https://banco-elas-frontend.onrender.com |
| API Java | Serviço web (Docker) | https://banco-elas-api.onrender.com |
| Serviço de fraude (Python) | Serviço web | https://projeto-final-banco-elas.onrender.com |
| Banco de dados | PostgreSQL (Neon) | _acesso restrito à equipe_ |

**Variáveis de ambiente da API:** `DB_URL`, `DB_USER`, `DB_PASSWORD`, `GROQ_API_KEY` e `ML_API_URL` (com o endereço do serviço de fraude). Elas ficam apenas no painel do Render e no `.env` local, que não é versionado.

**Verificação rápida:** `GET /health` no serviço de fraude deve responder `ok`, e `/swagger-ui.html` abre a documentação da API.

> ⏳ **Plano gratuito:** os serviços hibernam após um período sem uso e a primeira requisição pode levar cerca de 2 minutos (a API Java leva em torno de 2 minutos para iniciar). Se o serviço de fraude estiver dormindo, uma transferência pode ficar `PENDENTE` (RN09); basta repetir a operação depois que ele acordar.

---

## Limitações conhecidas

- O extrato lista apenas transações iniciadas pela conta (transferências recebidas não aparecem).
- O modelo foi treinado com uma base sintética pequena, o que gera falsos positivos, como transferências para contas recém-abertas.
- Não há autenticação nem perfis de acesso: o acesso é pelo número da conta, e a Elisa consulta a conta enviada pelo front, sem verificar titularidade.
- O banco é compartilhado entre os integrantes durante o desenvolvimento.
- No plano gratuito do Render, os serviços hibernam e a primeira requisição é lenta.
- O plano gratuito do Groq tem limite diário de consumo; ao atingi-lo, a Elisa fica indisponível até a renovação da cota.

---

## Implementações futuras

- Autenticação com **JWT** e perfis de acesso (cliente e administrador), já implementada em uma _pull request_ aberta e adiada por decisão da equipe.
- Vincular as ferramentas da Elisa à cliente autenticada.
- Identificadores em UUID em vez de numéricos.
- Incluir transferências recebidas no extrato.
- Retreinar o modelo com mais dados reais e avaliar outros algoritmos.
- Renovação visual do front-end (modo escuro e acessibilidade), em _pull request_ aberta.
- Integração e entrega contínuas (**CI/CD**) com GitHub Actions.
- Monitoramento e métricas da API.

---

## Equipe

**Equipe 4 · #ElasTech · SoulCode Academy · PagBank**

| Frente | Integrante                                              |
|---|---------------------------------------------------------|
| P1 | [Natasha Mendonça](https://github.com/natasha-mendonca) |
| P2 | [Janaina Oliveira](https://github.com/Janaina01)                                    |
| P3 | [Rosaline Souza](https://github.com/RosalineHSouza)                                      |
| P4 | [Beatriz Vasconcelos](https://github.com/beatrizvascconcelos-cell)                                 |
| P5 | [Juliana Ribeiro](https://github.com/jubsribs)                                     |
| P6 | [Mellyssa Mendes](https://github.com/mellyssamnds)                                     |

---

<div align="center">
Feito com 💜 pela Equipe 4 · #ElasTech
</div>
