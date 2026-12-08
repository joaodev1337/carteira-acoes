# ADR-0006 — Fachadas (Facade) para CNPJ e CVM com fontes reserva

- **Status:** Aceito · 07/12/2026
- **Código:** `corretora/DadosCadastraisFacade.java`, `corretora/RegistroCvmFacade.java`, `integracao/MonitorIntegracoes.java`
- **Testes:** `DadosCadastraisFacadeTest` (13 cenários), `RegistroCvmFacadeTest` (13 cenários), `CorretoraIntegrationTest`

## Contexto

Para cadastrar uma corretora o administrador informa só o CNPJ. Os dados vêm de várias APIs
públicas (BrasilAPI, CNPJ.ws, CEP, CVM), cada uma com formato e disponibilidade próprios.

## Decisão

Padrão **Facade**: o `CorretoraService` conversa com duas fachadas que escondem as fontes.

- `DadosCadastraisFacade`: BrasilAPI → se falhar, CNPJ.ws → se faltar endereço, completa
  pelo CEP. Nunca quebra: devolve vazio se nenhuma fonte responder.
- `RegistroCvmFacade`: BrasilAPI CVM → se a API cair (mas não em 404), lê o **ZIP de dados
  abertos da CVM**, com limite de 20 MB contra *zip bomb* e preferência pelo registro
  "EM FUNCIONAMENTO" quando o CNPJ se repete.

Todas as chamadas passam pelo `MonitorIntegracoes`, que mede tempo e falhas (métrica
`carteira.integracoes.chamadas`, Módulo 13).

## Alternativas

| Alternativa | Motivo da recusa |
|-------------|------------------|
| Chamar as APIs direto no serviço | Serviço inchado e difícil de testar |
| Uma só fonte | Uma instabilidade impediria cadastrar corretoras |

## Consequências

- (+) O serviço fica simples e as fontes são testadas isoladamente com mocks.
- (+) Os testes de 08/12/2026 encontraram e corrigiram a leitura do CSV da CVM quando o
  arquivo vem com BOM UTF-8 (a coluna CNPJ deixava de ser reconhecida).
- (−) Mais classes; compensado pela clareza e pela cobertura.
