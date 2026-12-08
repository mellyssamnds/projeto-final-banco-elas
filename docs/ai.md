# Assistente Virtual — Banco Elas

- Implementação da assistente virtual utilizando Spring AI e integração com a API da Groq (GPT-OSS 120B).
- Configuração da chave da API por variável de ambiente, evitando a exposição de credenciais.
- Gerenciamento de memória conversacional individualizada por `conversationId`.
- Implementação de system prompt para atendimento bancário, segurança financeira e prevenção de fraudes.
- Atendimento à RN10: a assistente não pode executar ou autorizar movimentações financeiras.
- Implementação das ferramentas de leitura `consultarSaldo`, `consultarUltimaTransacao` e `listarSuspeitas`, integradas aos serviços bancários existentes.
- Utilização de DTOs específicos para minimizar a exposição de dados financeiros ao modelo de linguagem.
- **Endpoint:** `POST /api/chat` — recebe a mensagem e o identificador da conversa, retornando a resposta da assistente.
- Validação por testes de memória, consultas financeiras, chamadas combinadas de ferramentas e segurança.
- As ferramentas financeiras são habilitadas pelo perfil `ai-test`, utilizando uma conta de demonstração previamente configurada.