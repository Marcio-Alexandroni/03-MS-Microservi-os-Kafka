# Matriz de requisitos

Cada requisito do enunciado tem a implementação correspondente e pelo menos um teste automatizado que o comprova.
Legenda dos testes: **U** = unitário · **I** = integração (Kafka embutido + H2 + API) · **E2E** = `scripts/e2e.sh` com o sistema real.

## MS 1: Atendimento e Triagem (ticket-service)

| # | Requisito | Implementação | Teste |
|---|---|---|---|
| 1.1 | Recebe o chamado | `ChamadoController#abrir` (POST `/api/chamados`) | I `abreChamadoComTodosOsCampos...` · E2E |
| 1.2 | Grava em banco próprio (H2) | `ChamadoService#abrir` → `ChamadoRepository` | I `consultaChamadoPorIdEListaChamados` · E2E |
| 1.3 | TECNICO → fila `chamado-tecnico` | `Categoria.TECNICO` + `PublicadorChamados` | U `CategoriaTest`, `PublicadorChamadosTest` · I `roteiaCadaCategoria...` · E2E |
| 1.4 | FINANCEIRO → fila `chamado-financeiro` | `Categoria.FINANCEIRO` + `PublicadorChamados` | U `CategoriaTest`, `PublicadorChamadosTest` · I `roteiaCadaCategoria...` · E2E |
| 1.5 | Mensagem com id, nome do cliente e descrição | `ChamadoMensagem(id, nomeCliente, descricao)` | U `PublicadorChamadosTest` · I `roteiaCadaCategoria...` (exatamente esses 3 campos) |
| 1.6 | GET `/api/chamados/{id}` | `ChamadoController#buscar` | I `consultaChamadoPorIdEListaChamados`, `retorna404...` · E2E |
| 1.7 | GET `/api/chamados` | `ChamadoController#listar` | I `consultaChamadoPorIdEListaChamados` · E2E |
| 1.8 | GET `/api/chamados/{id}/historico` | `ChamadoController#historico` + `HistoricoChamado` | I `registraHistoricoDeAberturaEEncaminhamento` · E2E |
| 1.9 | Campos: id, nomeCliente, email, telefone, categoria, descricao, status, dataAbertura | entidade `Chamado` | I `abreChamadoComTodosOsCampos...` |
| 1.10 | categoria = TECNICO ou FINANCEIRO | enum `Categoria` | U `existemSomenteAsDuasCategorias...` · I `rejeitaCategoriaInexistente` · E2E |
| 1.11 | status = ABERTO ou FECHADO | enum `StatusChamado` | U `novoChamadoNasceAberto...` · I `fechaChamado...` · E2E |
| 1.12 | Consistência: Kafka fora → nada gravado | `@Transactional` + `FalhaPublicacaoException` | I `FalhaKafkaRollbackTest` · U `falhaNoKafka...` |

## MS 2: Atendimento Técnico (technical-service)

| # | Requisito | Implementação | Teste |
|---|---|---|---|
| 2.1 | Consome `chamado-tecnico` e persiste | `ChamadoTecnicoListener` → `ChamadoTecnicoService#registrar` | I `consomeAFilaEPersiste...` · E2E |
| 2.2 | Na chegada, só id, nomeCliente e descricao | construtor `ChamadoTecnico(id, nome, descricao)` | I `consomeAFilaEPersisteSomenteIdNomeEDescricao` · E2E |
| 2.3 | Simula o encaminhamento à equipe técnica | log em `ChamadoTecnicoService#registrar` | (simulação, como pede o enunciado) |
| 2.4 | PUT `/api/chamados/tecnico/{id}` | `ChamadoTecnicoController#atualizar` | I `atualizaOsCamposTecnicos...`, `rejeita...`, `...404` · E2E |
| 2.5 | GET `/api/chamados/tecnico/{id}` | `ChamadoTecnicoController#buscar` | I `consultaPorIdELista`, `consultarChamadoInexistente...` |
| 2.6 | GET `/api/chamados/tecnico` | `ChamadoTecnicoController#listar` | I `consultaPorIdELista` · E2E |
| 2.7 | tipoConexao = FIBRA, RADIO ou CABO | enum `TipoConexao` | I `rejeitaTipoDeConexaoInexistente` |
| 2.8 | velocidadeContratada, velocidadeInformada, possuiSinal, enderecoInstalacao, necessitaVisita | entidade `ChamadoTecnico` | I `atualizaOsCamposTecnicosDoChamado` |
| 2.9 | Mensagem repetida não sobrescreve dados | `existsById` antes de gravar | U `ignoraMensagemDeChamadoJaRegistrado` · I `mensagemDuplicada...` |
| 2.10 | Mensagem inválida não trava a fila | tratamento em `ChamadoTecnicoListener` | I `mensagemInvalidaEDescartada...` |

## MS 3: Atendimento Financeiro (financial-service)

| # | Requisito | Implementação | Teste |
|---|---|---|---|
| 3.1 | Consome `chamado-financeiro` e persiste | `ChamadoFinanceiroListener` → `ChamadoFinanceiroService#registrar` | I `consomeAFilaEPersiste...` · E2E |
| 3.2 | PUT `/api/chamados/financeiro/{id}` | `ChamadoFinanceiroController#atualizar` | I `atualizaOsDadosDaFatura`, `rejeita...`, `...404` · E2E |
| 3.3 | GET `/api/chamados/financeiro/{id}` | `ChamadoFinanceiroController#buscar` | I `consultaPorIdELista`, `consultarChamadoInexistente...` |
| 3.4 | GET `/api/chamados/financeiro` | `ChamadoFinanceiroController#listar` | I `consultaPorIdELista` · E2E |
| 3.5 | numeroFatura, valorFatura, dataVencimento, dataPagamento | entidade `ChamadoFinanceiro` | I `atualizaOsDadosDaFatura` |
| 3.6 | formaPagamento = PIX, BOLETO ou CARTAO | enum `FormaPagamento` | I `rejeitaFormaDePagamentoInexistente` |
| 3.7 | Mensagem repetida não sobrescreve dados | `existsById` antes de gravar | U `ignoraMensagem...` · I `mensagemDuplicada...` |
| 3.8 | Mensagem inválida não trava a fila | tratamento em `ChamadoFinanceiroListener` | I `mensagemInvalidaEDescartada...` |

## MS 4: Spring Cloud Config Server (config-server)

| # | Requisito | Implementação | Teste |
|---|---|---|---|
| 4.1 | Centraliza as configurações | `@EnableConfigServer`, perfil `native` | I `ConfigServerApplicationTest` · E2E |
| 4.2 | Porta de cada serviço (`server.port`) | `config/*.yml`: 8081, 8082, 8083 | I `forneceConfiguracaoDo...`, `cadaServicoRecebeUmaPortaDiferente` · E2E |
| 4.3 | Acesso ao Kafka | `spring.kafka.*` em `config/*.yml` | I `forneceConfiguracaoDo...` |
| 4.4 | Acesso ao H2 de cada serviço | `spring.datasource.*` e `spring.h2.*` em `config/*.yml` | I `forneceConfiguracaoDo...` · E2E |
| 4.5 | Os serviços usam essas configurações | `spring.config.import: configserver:` em cada serviço | E2E (os serviços sobem nas portas 8081-8083, que existem apenas no config-server) |
