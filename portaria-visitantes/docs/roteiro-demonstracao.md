# Roteiro da apresentação (15 min: 10 de apresentação + 3 de perguntas)

## Antes do dia
- Cadastrar dados realistas (ex.: visitante "Marcos Oliveira", empresa "Metalúrgica Souza & Filhos"; nada de "teste" ou "asdf").
- Duas contas prontas e já logadas, uma em cada aparelho/emulador: anfitrião e porteiro.
- Agendar uma visita para **hoje** e outra para **amanhã**; imprimir os QR (ou deixar abertos em outra tela).
- Abrir previamente: console do Firestore (coleções `usuarios` e `visitas`), quadro do GitHub Projects e um PR revisado.
- Ensaiar com cronômetro. Cada integrante fala pelo menos um bloco.

## Blocos
| Bloco | Tempo | O que mostrar |
|---|---|---|
| O problema | 2 min | Porteiro liga para o ramal, ninguém atende, visitante espera; ninguém registra a saída; numa evacuação ninguém sabe quem está dentro. |
| A solução | 1 min | Dois perfis: anfitrião (agenda e gera QR) e porteiro (lê QR, registra entrada e saída, vê quem está dentro). |
| Demonstração | 5 min | Roteiro abaixo, com os dois aparelhos lado a lado. |
| Por dentro | 5 min | Coleção `visitas` e `usuarios` no console; uma regra barrando uma ação (ver abaixo); quadro do GitHub Projects; um PR revisado por outro integrante. |
| Próximos passos | 2 min | Complementares (aviso ao anfitrião, QR como imagem, histórico por empresa). Limitação honesta: o QR vale o dia inteiro (não confere o horário previsto) e o fuso fixo UTC-3 está nas regras. |

## Demonstração (roteiro mínimo do enunciado)
1. Anfitrião agenda uma visita para hoje e mostra o QR.
2. Porteiro lê o QR, confere os dados e registra a entrada. O nome aparece em "Quem está na fábrica agora".
3. Ler o mesmo QR de novo: o app recusa.
4. Ler o QR da visita marcada para amanhã: o app recusa.
5. Registrar a saída e ver a lista esvaziar (mostrar o estado vazio).

## Regra de segurança barrando alguém (bloco "Por dentro")
No console, em **Firestore > Regras > Playground**, simule um `update` em `visitas/{id}` autenticado como o **anfitrião** (`status: DENTRO`): negado, pois só o porteiro altera o status. Outras duas negações boas: porteiro tentando `create` em `visitas`; e `update` do porteiro em uma visita de **amanhã** (a data é conferida no servidor com `request.time`).
