// Testes das regras do Firestore. Executar com:  cd tests/firestore-rules && npm install && npm test
// Requer Java (o emulador do Firestore roda em Java) e acesso à internet para baixar o emulador.
const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
const {
  initializeTestEnvironment, assertFails, assertSucceeds,
} = require('@firebase/rules-unit-testing');
const { doc, setDoc, getDoc, updateDoc, deleteDoc, collection, query, where, getDocs,
  serverTimestamp, Timestamp } = require('firebase/firestore');

let env;

// "hoje" e "amanhã" no fuso de Brasília (mesma lógica das regras: UTC-3)
function diaBrasilia(deslocDias) {
  const d = new Date(Date.now() - 3 * 3600 * 1000 + deslocDias * 86400 * 1000);
  return d.toISOString().slice(0, 10);
}
const HOJE = () => diaBrasilia(0);
const AMANHA = () => diaBrasilia(1);
const ONTEM = () => diaBrasilia(-1);

const visitaBase = (extra = {}) => ({
  nomeVisitante: 'Marcos Oliveira', empresa: 'Metalúrgica Souza & Filhos',
  anfitriaoUid: 'anf1', data: HOJE(), horaPrevista: '14:30', status: 'AGENDADA', ...extra,
});

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-portaria',
    firestore: { rules: fs.readFileSync(path.join(__dirname, '../../firestore.rules'), 'utf8') },
  });
});
after(async () => env.cleanup());

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'usuarios/anf1'), { perfil: 'anfitriao' });
    await setDoc(doc(db, 'usuarios/anf2'), { perfil: 'anfitriao' });
    await setDoc(doc(db, 'usuarios/port1'), { perfil: 'porteiro' });
    await setDoc(doc(db, 'usuarios/semperfil'), {});
  });
});

const como = (uid) => env.authenticatedContext(uid).firestore();
async function semear(id, dados) {
  await env.withSecurityRulesDisabled(async (ctx) => setDoc(doc(ctx.firestore(), 'visitas/' + id), dados));
}

// ---------- NC3 / NC4 ----------
test('não autenticado não lê nem escreve', async () => {
  const db = env.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(db, 'visitas/x')));
  await assertFails(setDoc(doc(db, 'visitas/x'), visitaBase()));
  await assertFails(getDoc(doc(db, 'usuarios/anf1')));
});

test('usuário lê só o próprio perfil e não pode alterá-lo', async () => {
  await assertSucceeds(getDoc(doc(como('anf1'), 'usuarios/anf1')));
  await assertFails(getDoc(doc(como('anf1'), 'usuarios/port1')));
  await assertFails(updateDoc(doc(como('anf1'), 'usuarios/anf1'), { perfil: 'porteiro' }));
  await assertFails(setDoc(doc(como('novo'), 'usuarios/novo'), { perfil: 'porteiro' }));
});

// ---------- C1 ----------
test('C1: anfitrião cria visita AGENDADA em seu nome', async () => {
  await assertSucceeds(setDoc(doc(como('anf1'), 'visitas/v1'), visitaBase()));
});
test('C1: data anterior a hoje é negada', async () => {
  await assertFails(setDoc(doc(como('anf1'), 'visitas/v1'), visitaBase({ data: ONTEM() })));
});
test('C1: anfitrião não cria em nome de outro, nem com status DENTRO, nem com campo extra', async () => {
  await assertFails(setDoc(doc(como('anf1'), 'visitas/v1'), visitaBase({ anfitriaoUid: 'anf2' })));
  await assertFails(setDoc(doc(como('anf1'), 'visitas/v2'), visitaBase({ status: 'DENTRO' })));
  await assertFails(setDoc(doc(como('anf1'), 'visitas/v3'), visitaBase({ entradaEm: null })));
  await assertFails(setDoc(doc(como('anf1'), 'visitas/v4'), visitaBase({ nomeVisitante: '' })));
  await assertFails(setDoc(doc(como('anf1'), 'visitas/v5'), visitaBase({ horaPrevista: '25:99' })));
});
test('C1: porteiro e usuário sem perfil não criam visitas', async () => {
  await assertFails(setDoc(doc(como('port1'), 'visitas/v1'), visitaBase({ anfitriaoUid: 'port1' })));
  await assertFails(setDoc(doc(como('semperfil'), 'visitas/v1'), visitaBase({ anfitriaoUid: 'semperfil' })));
});

// ---------- leitura ----------
test('anfitrião lê só as próprias visitas; porteiro lê todas', async () => {
  await semear('v1', visitaBase());
  await assertSucceeds(getDoc(doc(como('anf1'), 'visitas/v1')));
  await assertFails(getDoc(doc(como('anf2'), 'visitas/v1')));
  await assertSucceeds(getDoc(doc(como('port1'), 'visitas/v1')));
  await assertSucceeds(getDocs(query(collection(como('anf1'), 'visitas'), where('anfitriaoUid', '==', 'anf1'))));
  await assertFails(getDocs(collection(como('anf1'), 'visitas')));
  await assertSucceeds(getDocs(query(collection(como('port1'), 'visitas'), where('status', '==', 'DENTRO'))));
});

// ---------- C3 / C4 ----------
test('C4: porteiro registra entrada de visita de HOJE com horário do servidor', async () => {
  await semear('v1', visitaBase());
  await assertSucceeds(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: serverTimestamp() }));
});
test('C4: entrada de visita de AMANHÃ é negada no servidor', async () => {
  await semear('v1', visitaBase({ data: AMANHA() }));
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: serverTimestamp() }));
});
test('C4: segunda entrada com o mesmo QR é negada', async () => {
  await semear('v1', visitaBase({ status: 'DENTRO', entradaEm: Timestamp.now() }));
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: serverTimestamp() }));
});
test('C4: entrada de visita FINALIZADA é negada', async () => {
  await semear('v1', visitaBase({ status: 'FINALIZADA', entradaEm: Timestamp.now(), saidaEm: Timestamp.now() }));
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: serverTimestamp() }));
});
test('C4: entradaEm com horário do cliente (adulterado) é negado', async () => {
  await semear('v1', visitaBase());
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: Timestamp.fromMillis(Date.now() - 3600 * 1000) }));
});
test('C4: porteiro não altera outros campos junto com a entrada', async () => {
  await semear('v1', visitaBase());
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: serverTimestamp(), empresa: 'Outra' }));
});
test('C4: pular AGENDADA -> FINALIZADA é negado', async () => {
  await semear('v1', visitaBase());
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'FINALIZADA', saidaEm: serverTimestamp() }));
});
test('anfitrião e usuário sem perfil não registram entrada', async () => {
  await semear('v1', visitaBase());
  await assertFails(updateDoc(doc(como('anf1'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: serverTimestamp() }));
  await assertFails(updateDoc(doc(como('semperfil'), 'visitas/v1'),
    { status: 'DENTRO', entradaEm: serverTimestamp() }));
});

// ---------- C5 ----------
test('C5: saída DENTRO -> FINALIZADA com horário do servidor', async () => {
  await semear('v1', visitaBase({ status: 'DENTRO', entradaEm: Timestamp.now() }));
  await assertSucceeds(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'FINALIZADA', saidaEm: serverTimestamp() }));
});
test('C5: saída duplicada e voltar a DENTRO são negados', async () => {
  await semear('v1', visitaBase({ status: 'FINALIZADA', entradaEm: Timestamp.now(), saidaEm: Timestamp.now() }));
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'),
    { status: 'FINALIZADA', saidaEm: serverTimestamp() }));
  await assertFails(updateDoc(doc(como('port1'), 'visitas/v1'), { status: 'DENTRO' }));
});
test('ninguém apaga visitas', async () => {
  await semear('v1', visitaBase());
  await assertFails(deleteDoc(doc(como('port1'), 'visitas/v1')));
  await assertFails(deleteDoc(doc(como('anf1'), 'visitas/v1')));
});
