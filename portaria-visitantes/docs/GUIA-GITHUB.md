# Guia de entrega no GitHub (NC8, ES1, ES2, ES3)

Eu não tenho acesso à sua conta do GitHub, então estes passos são feitos por vocês.

## 1. Usar o repositório existente
O grupo **já tem** o repositório: **não crie outro**.
```bash
git clone https://github.com/SEU_USUARIO/SEU_REPO.git && cd SEU_REPO
git checkout -b chore/atualiza-projeto
# copie os arquivos deste projeto para dentro da pasta clonada (sem apagar o .git)
git add .
git commit -m "chore: finaliza projeto 10"
git push -u origin chore/atualiza-projeto
```
Abra um Pull Request dessa branch para a `main`. **Não faça push forçado e não faça commit direto na `main`.**
(Só se o repositório estiver completamente vazio o commit inicial na `main` é aceitável; depois, tudo por PR.)

Antes de subir, confirme que `app/google-services.json` **não** aparece em `git status` (já está no `.gitignore`).
Em **Settings > Collaborators**, confirme que os outros 3 integrantes e o professor têm acesso.

## 2. Histórias como issues (ES1)
```bash
gh auth login
./scripts/criar-issues.sh SEU_USUARIO/techinova-portaria-visitantes
```
(ou crie as 6 issues à mão copiando de `docs/historias-de-usuario.md`).

## 3. Quadro no GitHub Projects (ES2)
1. Aba **Projects > New project > Board**.
2. Renomeie as colunas para **A fazer**, **Fazendo** e **Feito**.
3. Adicione as 6 issues e defina um **responsável** para cada uma.
4. Só mova para **Feito** quando todos os critérios de aceite funcionarem na demonstração.

## 4. Branch + Pull Request revisado (ES3)
Nada de commit direto na `main`. Cada integrante faz pelo menos uma história e revisa o PR de outro:
```bash
git checkout main && git pull origin main
git checkout -b feat/issue-1-agendamento
# ...codifique e teste...
git add .
git commit -m "feat: agendamento de visitas (C1)"
git push -u origin feat/issue-1-agendamento
```
No GitHub: **Compare & pull request**, escreva `Closes #1` na descrição e marque outro integrante em **Reviewers**.
O revisor baixa a branch, roda o app, confere os critérios de aceite, comenta no PR e só então **Approve > Merge**.

> Importante: o histórico precisa mostrar PRs abertos **e** revisados por cada um dos 4 integrantes.
> O código deste projeto já está pronto; para cumprir o ES3, divida os arquivos entre o grupo
> (ex.: Login/Main, Anfitrião, Porteiro, regras + README) e entrem por PR.

## 5. APK de debug e Release
1. Android Studio: **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
2. Arquivo: `app/build/outputs/apk/debug/app-debug.apk`.
3. GitHub: **Releases > Create a new release**, tag `v1.0.0`, anexe o APK e publique.

## 6. Demais entregáveis
- Pasta `docs/`: salve aqui os **slides em PDF** (máx. 6, com prints) e o **Checklist CORE** (`Checklist_CORE_Projeto10.docx`).
- **Vídeo**: grave a demonstração (roteiro em `docs/roteiro-demonstracao.md`) e suba como link não listado no YouTube ou Drive com acesso liberado.
- Cole o link do vídeo no README.
