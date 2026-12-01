#!/usr/bin/env bash
# Cria as 6 issues (histórias C1-C6) no repositório EXISTENTE, usando o GitHub CLI.
# Uso:  gh auth login   (uma vez)
#       ./scripts/criar-issues.sh  DONO/NOME_DO_REPO
# Depois, defina o responsável de cada issue (ES2):  gh issue edit N --add-assignee USUARIO
set -euo pipefail

REPO="${1:?Informe o repositório no formato dono/nome}"

criar() {
  gh issue create --repo "$REPO" --title "$1" --body "$2"
}

criar "[C1] Agendar visita" "**Como** anfitrião, **quero** cadastrar uma visita com nome do visitante, empresa, data e horário previsto **para** autorizar a entrada dele na fábrica.

- **Dado** que estou logado como anfitrião, **quando** preencho todos os campos e toco em \"Agendar e gerar QR Code\", **então** a visita é salva no Firestore com status \`AGENDADA\` e com o meu UID como anfitrião.
- **Dado** que deixei nome, empresa, data ou horário em branco, **quando** toco em agendar, **então** o app mostra a mensagem em português sob o campo e não grava nada.
- **Dado** que o seletor de data está aberto, **quando** tento escolher um dia anterior a hoje, **então** o dia não está disponível (e, se chegar um valor passado, o app recusa).
- **Dado** que toco várias vezes seguidas em agendar, **quando** a gravação está em andamento, **então** só uma visita é criada.

**Critérios de aceite:** veja a lista acima; a issue só vai para Feito quando todos funcionarem na demonstração."

criar "[C2] Gerar QR Code da visita" "**Como** anfitrião, **quero** que o app gere um QR Code com o id da visita **para** mostrá-lo ou enviá-lo ao visitante.

- **Dado** que a visita foi salva, **quando** o Firestore confirma, **então** o QR Code aparece na tela com nome, empresa, data e horário.
- **Dado** que o QR está na tela, **quando** giro o celular, **então** o QR e os dados continuam visíveis.
- **Dado** que tenho visitas já agendadas, **quando** toco em uma delas na lista, **então** o QR dela é exibido novamente.
- **Dado** que o QR está na tela, **quando** toco em \"Compartilhar QR Code\", **então** o Android abre as opções para enviar a imagem.

**Critérios de aceite:** veja a lista acima; a issue só vai para Feito quando todos funcionarem na demonstração."

criar "[C3] Ler QR e registrar entrada" "**Como** porteiro, **quero** ler o QR do visitante e conferir os dados **para** registrar a entrada.

- **Dado** um QR válido para hoje, **quando** leio com a câmera, **então** o app mostra nome, empresa e horário previsto para eu confirmar ou cancelar.
- **Dado** que confirmo a entrada, **quando** o app grava no Firestore, **então** o status vira \`DENTRO\` e \`entradaEm\` é salvo como Timestamp do servidor.
- **Dado** que cancelo a confirmação, **quando** fecho a janela, **então** nada é alterado na visita.

**Critérios de aceite:** veja a lista acima; a issue só vai para Feito quando todos funcionarem na demonstração."

criar "[C4] Validade por data e bloqueio de dupla entrada" "**Como** porteiro, **quero** que o app recuse QR inexistente, fora da data e já usado **para** manter a segurança da fábrica.

- **Dado** um QR de visita marcada para outro dia, **quando** leio na portaria, **então** o app recusa e informa a data correta (e as regras do Firestore também negam a gravação).
- **Dado** um QR que já teve entrada registrada, **quando** leio novamente, **então** o app recusa e avisa que o visitante já está dentro (ou que a visita já foi encerrada).
- **Dado** um QR que não existe no sistema, **quando** leio, **então** o app mostra \"Agendamento não encontrado\".
- **Dado** que dois porteiros leem o mesmo QR ao mesmo tempo, **quando** ambos confirmam, **então** só uma entrada é registrada (transação).

**Critérios de aceite:** veja a lista acima; a issue só vai para Feito quando todos funcionarem na demonstração."

criar "[C5] Registrar saída" "**Como** porteiro, **quero** registrar a saída do visitante **para** encerrar a visita.

- **Dado** um visitante com status \`DENTRO\`, **quando** toco em \"Registrar saída\" e confirmo, **então** o status vira \`FINALIZADA\` e \`saidaEm\` é gravado.
- **Dado** que a saída foi registrada, **quando** a atualização conclui, **então** o visitante some da lista de presentes.
- **Dado** que a saída já foi registrada em outro aparelho, **quando** tento registrar de novo, **então** o app recusa e nada muda.

**Critérios de aceite:** veja a lista acima; a issue só vai para Feito quando todos funcionarem na demonstração."

criar "[C6] Quem está na fábrica agora" "**Como** porteiro, **quero** ver em tempo real quem está dentro da fábrica e a hora de entrada **para** saber quem evacuar numa emergência.

- **Dado** que uma entrada é registrada em outro aparelho, **quando** olho a tela do porteiro, **então** o visitante aparece sozinho, com nome, empresa, horário de entrada e o contador sobe.
- **Dado** que uma saída é registrada, **quando** olho a tela, **então** o visitante some sozinho e o contador desce.
- **Dado** que não há ninguém com status \`DENTRO\`, **quando** abro a tela, **então** vejo \"Nenhum visitante na fábrica no momento.\"

**Critérios de aceite:** veja a lista acima; a issue só vai para Feito quando todos funcionarem na demonstração."

echo "Issues criadas. Agora: Projects > New project > Board, colunas A fazer / Fazendo / Feito, adicione as issues e defina um responsável em cada uma."
