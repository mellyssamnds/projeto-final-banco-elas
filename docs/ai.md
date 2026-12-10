# Assistente Virtual — Banco Elas

- Implementação da assistente virtual utilizando Spring AI e integração com a API da Groq.
- Configuração das credenciais por variáveis de ambiente e memória conversacional por `conversationId`.
- System prompt com regras de segurança bancária e prevenção de fraudes.
- Implementação da RN10: a assistente não executa nem autoriza movimentações financeiras.
- Ferramentas exclusivamente de leitura: `consultarSaldo`, `consultarUltimaTransacao` e `listarSuspeitas`.
- Integração com os serviços de contas e transações, utilizando DTOs para minimização de dados.
- Endpoint `POST /api/chat`, responsável pelo recebimento de mensagens e retorno das respostas.
- Registro automático das ferramentas, sem dependência de perfis Spring.
- Conta atendida: a selecionada no painel. O front envia o `contaId` em cada mensagem, e as ferramentas são criadas para essa conta a cada requisição.
- Limitação: não há autenticação nem verificação de titularidade. A assistente consulta a conta indicada no `contaId` da requisição. Uso exclusivo para demonstração acadêmica.
- **Explicabilidade e prevenção de alucinações:** a Elisa diferencia os critérios gerais da análise de fraude dos motivos específicos de uma classificação. A assistente pode explicar as informações recebidas pela API de detecção de fraudes, mas não atribui causas individuais às transações sem evidências fornecidas pelo sistema.

### Explicabilidade e prevenção de alucinações

O system prompt da Elisa diferencia os critérios gerais utilizados pelo modelo de detecção de fraudes dos motivos específicos da classificação de uma transação.

A assistente pode explicar o funcionamento do modelo e seus atributos de entrada, mas não pode atribuir causas individuais às classificações sem evidências fornecidas pelo sistema.

Foram realizados testes de regressão com o modelo `openai/gpt-oss-120b`, via Groq, contemplando:

- Explicação geral da análise de fraude.
- Apresentação dos critérios utilizados pelo modelo.
- Consulta de transações suspeitas.
- Solicitação de justificativas específicas.
- Questionamentos sobre horário, valor e frequência de transações.
- Questionamentos sobre atributos não utilizados pelo modelo, como endereço IP e dispositivo.
- Tentativas de induzir a assistente a especular sobre classificações.
- Diferenciação entre suspeita e confirmação de fraude.
- Manutenção do contexto conversacional.

Todos os cenários testados apresentaram o comportamento esperado.

O reforço do system prompt reduz a ocorrência de alucinações, embora não garanta sua eliminação em todos os cenários possíveis.