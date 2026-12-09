# Assistente Virtual — Banco Elas

- Implementação da assistente virtual utilizando Spring AI e integração com a API da Groq.
- Configuração das credenciais por variáveis de ambiente.
- Gerenciamento de memória conversacional por `conversationId`.
- System prompt com regras de segurança bancária e prevenção de fraudes.
- Implementação da RN10: a assistente não executa nem autoriza movimentações financeiras.
- Ferramentas exclusivamente de leitura: `consultarSaldo`, `consultarUltimaTransacao` e `listarSuspeitas`.
- Integração com os serviços de contas e transações existentes.
- Endpoint `POST /api/chat`, responsável pelo recebimento de mensagens e retorno das respostas.
- As ferramentas são registradas automaticamente durante a inicialização do backend.
- Para demonstração, configure `GROQ_API_KEY` e `AI_CONTA_ID` no arquivo `.env`, utilizando uma conta fictícia cadastrada no banco.