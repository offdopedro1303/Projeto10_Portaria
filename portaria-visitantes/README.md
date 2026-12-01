# TechInova — Portaria e Visitantes (Projeto 10)

Aplicativo Android em **Java** (XML + Material Components) com **Firebase Authentication**, **Cloud Firestore** e **ZXing** para controlar a entrada e a saída de visitantes de uma fábrica por **QR Code**.

> Atividade avaliativa de Desenvolvimento de Aplicativos Móveis — UNISENAI · TechInova: apps para o chão de fábrica.

## Integrantes
| Nome | GitHub | Responsável por |
|---|---|---|
| *(preencher)* | @usuario-1 | *(ex.: C1 + C2 — Anfitrião)* |
| *(preencher)* | @usuario-2 | *(ex.: C3 + C4 — Leitura e validação)* |
| *(preencher)* | @usuario-3 | *(ex.: C5 + C6 — Saída e painel)* |
| *(preencher)* | @usuario-4 | *(ex.: NC1/NC3/NC4 — Login, regras, perfis)* |

## O problema
O visitante chega, o porteiro liga para o ramal do anfitrião, ninguém atende e o visitante espera vinte minutos. Na saída, ninguém registra. Se houver uma evacuação, a portaria não sabe quem está dentro da fábrica.

## A solução
O **anfitrião** agenda a visita no app e recebe um **QR Code** exclusivo. Na portaria, o **porteiro** lê o QR, confere os dados e registra a **entrada**; depois registra a **saída**. A tela **"Quem está na fábrica agora"** mostra, em tempo real, quem está dentro e desde que horas.

## Perfis
| Perfil | O que faz |
|---|---|
| **Anfitrião** | Agenda visitas (nome, empresa, data, horário), gera/consulta/compartilha o QR Code e acompanha o status das suas visitas. |
| **Porteiro** | Lê o QR, confere os dados, registra entrada e saída e vê quem está na fábrica agora. |

O perfil **nunca é escolhido no app**: é gravado manualmente no Console do Firebase em `usuarios/{uid}.perfil` (`anfitriao` ou `porteiro`, em minúsculas e sem acento).

## Prints das telas
> Os prints devem ser **capturas reais** do app rodando (emulador ou aparelho). Salve em `docs/prints/` com os nomes abaixo e eles aparecerão aqui.

| Login | Anfitrião — agendar + QR | Anfitrião — minhas visitas |
|---|---|---|
| ![Login](docs/prints/01-login.png) | ![Agendar](docs/prints/02-anfitriao-qr.png) | ![Visitas](docs/prints/03-anfitriao-lista.png) |

| Porteiro — leitura/confirmação | Porteiro — quem está na fábrica | Estado vazio |
|---|---|---|
| ![Confirmar](docs/prints/04-porteiro-confirmar.png) | ![Presentes](docs/prints/05-porteiro-presentes.png) | ![Vazio](docs/prints/06-porteiro-vazio.png) |

## Como executar
Requisitos: Android Studio (Koala ou mais novo), JDK 17 (o do Android Studio serve), emulador ou aparelho com câmera (para ler QR).

1. Clone o repositório e abra a pasta no Android Studio. Aguarde o *Gradle Sync*.
2. Coloque o seu `google-services.json` em `app/google-services.json` (veja abaixo). **Esse arquivo não vai para o GitHub** (está no `.gitignore`).
3. Configure o Firebase (próxima seção) e rode **Run ▶** no emulador/aparelho.
4. APK de debug: **Build > Build Bundle(s) / APK(s) > Build APK(s)** → `app/build/outputs/apk/debug/app-debug.apk` (anexar na aba **Releases**).

## Como configurar o Firebase
1. No [Firebase Console](https://console.firebase.google.com/), use o projeto do grupo (não crie outro).
2. **Authentication > Sign-in method:** ative **E-mail/senha**.
3. **Firestore Database:** crie o banco (modo produção).
4. **Configurações do projeto > Seus apps:** o app Android deve ter o pacote `com.techinova.portaria`. Baixe o `google-services.json` e salve em `app/`.
5. **Firestore > Regras:** cole o conteúdo de [`firestore.rules`](firestore.rules) e clique em **Publicar**.
6. **Authentication > Users:** crie (ou deixe criar pelo botão *Criar conta* do app) os usuários de teste.
7. **Firestore > Iniciar coleção** `usuarios`; para cada usuário, crie o documento com **ID = UID do usuário** (copie em Authentication > Users) e o campo `perfil` (string): `anfitriao` ou `porteiro`.
8. *(Opcional)* **Regras > Playground** para testar (veja [`docs/TESTES.md`](docs/TESTES.md)).

### Modelo de dados
```
usuarios/{uid}   perfil: "anfitriao" | "porteiro"
visitas/{id}     nomeVisitante, empresa, anfitriaoUid, data ("yyyy-MM-dd"), horaPrevista ("HH:mm"),
                 status ("AGENDADA" -> "DENTRO" -> "FINALIZADA"),
                 entradaEm (Timestamp, horário do servidor), saidaEm (Timestamp, horário do servidor)
```
O conteúdo do QR Code é o **id do documento** em `visitas`.

## Contas de teste
Crie as contas no Firebase e **preencha com os e-mails do grupo**. Não publique senhas reais: informe-as só na apresentação.

| Perfil | E-mail de teste | Senha |
|---|---|---|
| Anfitrião | anfitriao@techinova.com.br *(exemplo)* | *(definida pelo grupo, não versionar)* |
| Porteiro | porteiro@techinova.com.br *(exemplo)* | *(definida pelo grupo, não versionar)* |

Dados de exemplo para a demonstração: [`docs/DADOS-DEMONSTRACAO.md`](docs/DADOS-DEMONSTRACAO.md).

## Requisitos
Status honesto de cada item em [`docs/Checklist_CORE_Projeto10.docx`](docs/Checklist_CORE_Projeto10.docx).

| ID | Onde está |
|---|---|
| NC1 | `LoginActivity`, `MainActivity` (sessão persistente), menu **Sair** |
| NC2 | Snapshot listeners em `AnfitriaoActivity` e `PorteiroActivity` (criados em `onStart`, removidos em `onStop`) |
| NC3 | `firestore.rules` + `tests/firestore-rules/` |
| NC4 | `usuarios/{uid}.perfil` lido em `MainActivity`, que direciona para a tela do perfil |
| NC5 | `VisitaAdapter` (RecyclerView) + estados vazios |
| NC6 | Validações com `TextInputLayout.setError` e mensagens em português |
| NC7 | `AnfitriaoViewModel` (QR) + `onSaveInstanceState` (campos) + reabertura da confirmação no porteiro |
| NC8 | Este README |
| C1 | `AnfitriaoActivity` + `AnfitriaoViewModel.agendar` |
| C2 | `AnfitriaoActivity.exibirQr` (QR = id do documento), reabrir pela lista, compartilhar como imagem |
| C3 | `PorteiroActivity.processarQr` / `registrarEntrada` |
| C4 | Data + status no app, **transação** e **regras do Firestore** (ver limitações) |
| C5 | `PorteiroActivity.registrarSaida` (transação `DENTRO → FINALIZADA`) |
| C6 | Tela do porteiro: lista `status == DENTRO` em tempo real, contador e estado vazio |

## Engenharia de software
- **ES1 — Histórias:** [`docs/historias-de-usuario.md`](docs/historias-de-usuario.md) (uma por requisito CORE, com Dado/Quando/Então) e as issues do repositório.
- **ES2 — Quadro:** aba **Projects** (A fazer / Fazendo / Feito), uma issue por história com responsável.
- **ES3 — Branch + PR:** nada de commit direto na `main`; cada história em uma branch e um PR com `Closes #N`, revisado por outro integrante. Passo a passo em [`docs/GUIA-GITHUB.md`](docs/GUIA-GITHUB.md).

## Segurança e limitações conhecidas
Detalhes em [`docs/SEGURANCA-E-LIMITACOES.md`](docs/SEGURANCA-E-LIMITACOES.md). Resumo:
- A **data da visita é conferida no servidor** pelas regras (`request.time` em UTC-3, fuso de Brasília). Se o Brasil voltar a adotar horário de verão, o deslocamento nas regras precisa ser ajustado.
- A data de entrada vale para o **dia inteiro**; o app **não** recusa chegada antes/depois do *horário previsto*.
- O porteiro consegue ler todas as visitas (necessário para ler QR e listar presentes).
- Offline: a leitura do QR e as gravações dependem de conexão; sem rede o app mostra mensagem de erro e não derruba.

## Estrutura
```
app/src/main/java/com/techinova/portaria/
  MainActivity         splash + roteamento por perfil (NC1, NC4)
  LoginActivity        login e cadastro
  AnfitriaoActivity    agendar visita, QR, compartilhar, minhas visitas
  AnfitriaoViewModel   gravação da visita e QR preservado na rotação
  PorteiroActivity     ler QR, entrada, saída, quem está na fábrica
  VisitaAdapter        RecyclerView das duas telas
  Datas                datas/horas no fuso de Brasília
  model/Visita         modelo do Firestore
firestore.rules        regras de segurança
tests/firestore-rules  testes automatizados das regras (emulador)
docs/                  histórias, checklist, roteiro, testes, guia do GitHub, slides
```
