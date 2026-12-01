# Segurança e limitações (NC3, C4)

## Camadas de proteção
| Regra de negócio | App | Transação | Regras do Firestore |
|---|---|---|---|
| QR inexistente | ✔ "Agendamento não encontrado" | ✔ | (leitura só autenticado) |
| Visita de outro dia | ✔ (data de Brasília) | ✔ (relê a visita no servidor) | ✔ `data == hojeBrasilia()` com `request.time` |
| Segunda entrada | ✔ | ✔ só aceita `AGENDADA` | ✔ só `AGENDADA → DENTRO` |
| Visita já finalizada | ✔ | ✔ | ✔ nenhuma transição sai de `FINALIZADA` |
| Duas leituras simultâneas | — | ✔ transação (uma vence, a outra aborta) | ✔ a segunda vê `DENTRO` e é negada |
| Saída duplicada / sem entrada | ✔ | ✔ só `DENTRO` | ✔ só `DENTRO → FINALIZADA` |
| Horário de entrada/saída adulterado | — | usa `FieldValue.serverTimestamp()` | ✔ `entradaEm/saidaEm == request.time` |
| Quem pode o quê | menu por perfil | — | ✔ só anfitrião cria; só porteiro altera status |
| Perfil escolhido pelo usuário | não existe tela | — | ✔ `usuarios/{uid}` somente leitura |
| Campos extras na criação | — | — | ✔ conjunto fechado de 6 campos |

## Limitações (ditas com honestidade)
1. **Fuso fixo UTC-3.** O servidor não conhece o fuso do usuário; as regras calculam "hoje" como `request.time − 3h`. Vale para o Brasil sem horário de verão (extinto em 2019). Se isso mudar, ajuste a função `hojeBrasilia()` em `firestore.rules`.
2. **Só o dia, não a hora.** O QR vale o dia inteiro marcado. O `horaPrevista` é informativo; chegar cedo ou tarde não é recusado.
3. **A data de agendamento (C1) também é validada nas regras** (`data >= hoje`), mas o formato é conferido por regex, não por calendário (ex.: `2026-02-31` passa na regra; o seletor do app não gera datas inexistentes).
4. **O porteiro lê todas as visitas.** É o mínimo para ler o QR de qualquer anfitrião. Uma melhoria futura seria expor só a visita do QR lido via Cloud Function.
5. **Offline.** Leitura de QR e transações exigem conexão; o app avisa e não trava. O cadastro de visita pode ficar pendente (o Firestore reenvia ao voltar a rede), e por isso o app avisa para não cadastrar duas vezes quando a conexão está lenta.
6. **Sem Cloud Functions / sem App Check.** Fora do escopo do MVP.

## Como o grupo deve validar as regras (NC3)
1. Publicar `firestore.rules` no Console (Firestore > Regras > Publicar).
2. Rodar os testes automatizados: `cd tests/firestore-rules && npm install && npm test` (precisa de Java e internet para baixar o emulador).
3. Ou usar o **Playground de regras** do Console com os cenários de [`TESTES.md`](TESTES.md).

> Os testes em `tests/firestore-rules` foram escritos, mas **não foram executados** no ambiente em que o código foi preparado (sem acesso ao emulador). Rodem-nos antes de marcar NC3/C4 como "Feito".
