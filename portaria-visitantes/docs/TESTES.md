# Plano e registro de testes

Legenda: **PENDENTE** = ainda não executado por nenhum integrante. Troque para **OK** ou **FALHOU** (com observação) à medida que o grupo executar. Nenhum item abaixo foi marcado como OK por quem preparou o código, porque o ambiente de preparação não tinha Android SDK, emulador nem acesso ao Firebase.

## Verificações estáticas já feitas
| Verificação | Resultado |
|---|---|
| Sintaxe de todos os `.java` (javac, fase de análise sintática) | OK (sem erros de sintaxe) |
| Todo `R.*` e `@recurso` usado existe em `res/` | OK (script de conferência) |
| XML válido (layouts, drawables, manifest) | OK (xmllint) |
| Compilação Gradle / APK | **PENDENTE** (não há SDK neste ambiente) |
| Regras do Firestore no emulador | **PENDENTE** |

## Roteiro funcional (aparelhos: A = anfitrião, B = porteiro)
| # | Cenário | Resultado esperado | Status |
|---|---|---|---|
| 1 | Criar conta pelo app | Conta criada; sem perfil, o app avisa e oferece Sair | PENDENTE |
| 2 | Login | Entra e vai para a tela do perfil | PENDENTE |
| 3 | Login do anfitrião | Abre a tela do anfitrião com saudação | PENDENTE |
| 4 | Login do porteiro | Abre a tela do porteiro | PENDENTE |
| 5 | Agendar visita (A) | Documento em `visitas` com status AGENDADA e `anfitriaoUid` correto | PENDENTE |
| 6 | QR gerado (A) | QR + nome, empresa, data e hora na tela | PENDENTE |
| 7 | Reabrir QR pela lista (A) | Toque no cartão mostra o QR | PENDENTE |
| 8 | Ler QR em outro aparelho (B) | Diálogo com nome, empresa, data, horário | PENDENTE |
| 9 | Confirmar entrada (B) | Status DENTRO, `entradaEm` preenchido | PENDENTE |
| 10 | Lista atualiza sozinha (B e A) | B mostra o visitante; A vê "Dentro da fábrica" | PENDENTE |
| 11 | Ler o mesmo QR de novo (B) | "já está dentro… não pode ser usado duas vezes" | PENDENTE |
| 12 | Ler QR de visita de amanhã (B) | "marcada para dd/mm, e não para hoje" | PENDENTE |
| 13 | Registrar saída (B) | Confirmação; status FINALIZADA; `saidaEm` preenchido | PENDENTE |
| 14 | Remoção da lista (B) | Visitante some; contador desce | PENDENTE |
| 15 | Estado vazio (B) | "Nenhum visitante na fábrica no momento." | PENDENTE |
| 16 | Perfil não autorizado | No Playground: anfitrião tentando `update` e porteiro tentando `create` são negados | PENDENTE |
| 17 | Girar a tela preenchendo o formulário (A) e com QR na tela | Campos e QR preservados | PENDENTE |
| 18 | Sair e entrar de novo | Volta ao login; ao entrar, vai para a tela correta; fechar e reabrir o app mantém a sessão | PENDENTE |
| 19 | Toques repetidos em "Agendar" | Apenas 1 documento criado | PENDENTE |
| 20 | QR de outro sistema (ex.: link) | "QR inválido" | PENDENTE |
| 21 | Dois porteiros confirmando o mesmo QR | Só um registra | PENDENTE |
| 22 | Modo avião ao ler QR | Mensagem de conexão, sem crash | PENDENTE |

## Cenários para o Playground de regras (Console > Firestore > Regras)
Documento `visitas/teste1` com `status: AGENDADA`, `data: <hoje>`, `anfitriaoUid: <uid do anfitrião>`.
- *update* autenticado como **anfitrião** `{status: DENTRO, entradaEm: request.time}` → **negado**.
- *update* autenticado como **porteiro** com `data` de amanhã → **negado**; com `data` de hoje → **permitido**.
- *create* autenticado como **porteiro** → **negado**.
- *update* em `usuarios/{uid}` trocando `perfil` → **negado**.
