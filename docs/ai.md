# Assistente Virtual — Banco Elas

- Implementação da assistente virtual utilizando Spring AI e integração com a API da Groq.
- Configuração das credenciais por variáveis de ambiente e memória conversacional por `conversationId`.
- System prompt com regras de segurança bancária e prevenção de fraudes.
- Implementação da RN10: a assistente não executa nem autoriza movimentações financeiras.
- Ferramentas exclusivamente de leitura: `consultarSaldo`, `consultarUltimaTransacao` e `listarSuspeitas`.
- Integração com os serviços de contas e transações, utilizando DTOs para minimização de dados.
- Endpoint `POST /api/chat`, responsável pelo recebimento de mensagens e retorno das respostas.
- Registro automático das ferramentas, sem dependência de perfis Spring.
- Configuração da conta de demonstração por `AI_CONTA_ID`, com valor padrão igual a `1`.
- Limitação: as ferramentas utilizam uma conta fictícia fixa, compartilhada entre os usuários da assistente, sem autenticação ou verificação de titularidade. Uso exclusivo para demonstração acadêmica.
- Prevenção de alucinações: o system prompt restringe as respostas financeiras aos dados retornados pelas ferramentas, proibindo a geração de hipóteses ou justificativas não fornecidas pelo sistema de detecção de fraudes.