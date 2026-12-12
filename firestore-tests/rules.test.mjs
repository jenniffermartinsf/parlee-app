// Testes das regras do Firestore (firestore.rules) no emulador.
// Rodar a partir desta pasta:
//   npx firebase emulators:exec --only firestore --project demo-parlee "node --test"
import { readFileSync } from 'node:fs';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  increment,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
} from 'firebase/firestore';

const HOUSE = 'casa1';
const CODE = 'PRL-AB23';

let env;

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-parlee',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8') },
  });
});

after(async () => {
  await env?.cleanup();
});

// Casa já existente: a Ana é dona e membro; a moradora r2 ainda não tem conta.
beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'houses', HOUSE), {
      name: 'Casa Azul',
      inviteCode: CODE,
      ownerUid: 'ana',
      currentWeekId: 'w1',
    });
    await setDoc(doc(db, 'houses', HOUSE, 'members', 'ana'), {
      name: 'Ana',
      residentId: 'r1',
      code: CODE,
    });
    await setDoc(doc(db, 'houses', HOUSE, 'residents', 'r1'), {
      name: 'Ana',
      colorHex: '#FF8A65',
      weeklyPoints: 0,
      uid: 'ana',
    });
    await setDoc(doc(db, 'houses', HOUSE, 'residents', 'r2'), {
      name: 'Paloma',
      colorHex: '#4DB6AC',
      weeklyPoints: 0,
      uid: null,
    });
    await setDoc(doc(db, 'houses', HOUSE, 'chores', 'c1'), {
      title: 'Lavar a louça',
      effortPoints: 30,
      isOutdoor: false,
      assignedResidentId: 'r1',
      isCompleted: false,
      aiJustification: null,
    });
    await setDoc(doc(db, 'houses', HOUSE, 'weeks', 'w1'), { prize: 'Pizza', startedAt: 1, isPaid: false });
    await setDoc(doc(db, 'inviteCodes', CODE), { houseId: HOUSE });
    await setDoc(doc(db, 'users', 'ana'), { name: 'Ana', email: 'ana@exemplo.com', houseId: HOUSE });
  });
});

const dbOf = (uid) => env.authenticatedContext(uid).firestore();

describe('criar casa', () => {
  test('dono cria casa, membro de si mesmo e código de convite', async () => {
    const db = dbOf('bia');
    const batch = writeBatch(db);
    batch.set(doc(db, 'houses', 'casa2'), {
      name: 'Casa Verde',
      inviteCode: 'PRL-CD45',
      ownerUid: 'bia',
      currentWeekId: 'w1',
      createdAt: serverTimestamp(),
    });
    batch.set(doc(db, 'houses', 'casa2', 'members', 'bia'), {
      name: 'Bia',
      residentId: 'r1',
      code: 'PRL-CD45',
      joinedAt: serverTimestamp(),
    });
    batch.set(doc(db, 'houses', 'casa2', 'residents', 'r1'), {
      name: 'Bia',
      colorHex: '#FF8A65',
      weeklyPoints: 0,
      uid: 'bia',
    });
    batch.set(doc(db, 'houses', 'casa2', 'weeks', 'w1'), { prize: '', startedAt: 1, isPaid: false });
    batch.set(doc(db, 'houses', 'casa2', 'chores', 'c1'), {
      title: 'Tirar o lixo',
      effortPoints: 10,
      isOutdoor: false,
      assignedResidentId: null,
      isCompleted: false,
      aiJustification: null,
    });
    batch.set(doc(db, 'inviteCodes', 'PRL-CD45'), { houseId: 'casa2' });
    batch.set(doc(db, 'users', 'bia'), { name: 'Bia', email: 'bia@exemplo.com', houseId: 'casa2' });
    await assertSucceeds(batch.commit());
  });

  test('ninguém cria casa em nome de outra pessoa', async () => {
    const db = dbOf('bia');
    await assertFails(
      setDoc(doc(db, 'houses', 'casa2'), { name: 'Casa', inviteCode: 'PRL-CD45', ownerUid: 'ana' }),
    );
  });

  test('ninguém cria código de convite para a casa de outra pessoa', async () => {
    const db = dbOf('caio');
    await assertFails(setDoc(doc(db, 'inviteCodes', 'PRL-ZZ99'), { houseId: HOUSE }));
  });
});

describe('acesso à casa', () => {
  test('pessoa de fora não lê a casa nem as tarefas', async () => {
    const db = dbOf('caio');
    await assertFails(getDoc(doc(db, 'houses', HOUSE)));
    await assertFails(getDocs(collection(db, 'houses', HOUSE, 'chores')));
    await assertFails(getDoc(doc(db, 'houses', HOUSE, 'chores', 'c1')));
  });

  test('ninguém lista casas', async () => {
    await assertFails(getDocs(collection(dbOf('ana'), 'houses')));
  });

  test('sem login não lê nada', async () => {
    const db = env.unauthenticatedContext().firestore();
    await assertFails(getDoc(doc(db, 'houses', HOUSE)));
    await assertFails(getDoc(doc(db, 'inviteCodes', CODE)));
  });

  test('membro não troca o dono nem o código da casa', async () => {
    const db = dbOf('ana');
    await assertFails(updateDoc(doc(db, 'houses', HOUSE), { ownerUid: 'caio' }));
    await assertFails(updateDoc(doc(db, 'houses', HOUSE), { inviteCode: 'PRL-ZZ99' }));
    await assertSucceeds(updateDoc(doc(db, 'houses', HOUSE), { name: 'Casa Azul Clara' }));
  });
});

describe('entrar com código', () => {
  test('entra com o código certo', async () => {
    const db = dbOf('bia');
    await assertSucceeds(
      setDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), {
        name: 'Bia',
        residentId: 'r2',
        code: CODE,
        joinedAt: serverTimestamp(),
      }),
    );
    // Já como membro, liga a conta à moradora e passa a ler as tarefas.
    await assertSucceeds(updateDoc(doc(db, 'houses', HOUSE, 'residents', 'r2'), { uid: 'bia' }));
    await assertSucceeds(getDocs(collection(db, 'houses', HOUSE, 'chores')));
  });

  test('entra com código errado', async () => {
    const db = dbOf('bia');
    await assertFails(
      setDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), { name: 'Bia', residentId: null, code: 'PRL-ZZ99' }),
    );
    await assertFails(setDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), { name: 'Bia', residentId: null }));
  });

  test('ninguém cria membro para outro uid', async () => {
    // Nem a dona da casa, nem com o código certo.
    await assertFails(
      setDoc(doc(dbOf('ana'), 'houses', HOUSE, 'members', 'bia'), { name: 'Bia', residentId: null, code: CODE }),
    );
    await assertFails(
      setDoc(doc(dbOf('caio'), 'houses', HOUSE, 'members', 'bia'), { name: 'Bia', residentId: null, code: CODE }),
    );
  });

  test('membro que saiu perde o acesso', async () => {
    const db = dbOf('bia');
    await assertSucceeds(
      setDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), { name: 'Bia', residentId: null, code: CODE }),
    );
    await assertSucceeds(getDoc(doc(db, 'houses', HOUSE)));
    await assertSucceeds(deleteDoc(doc(db, 'houses', HOUSE, 'members', 'bia')));
    await assertFails(getDoc(doc(db, 'houses', HOUSE)));
    await assertFails(getDocs(collection(db, 'houses', HOUSE, 'chores')));
    await assertFails(updateDoc(doc(db, 'houses', HOUSE, 'chores', 'c1'), { isCompleted: true }));
  });
});

describe('tarefas', () => {
  test('membro conclui tarefa e incrementa pontos', async () => {
    const db = dbOf('ana');
    const batch = writeBatch(db);
    batch.update(doc(db, 'houses', HOUSE, 'chores', 'c1'), { isCompleted: true });
    batch.update(doc(db, 'houses', HOUSE, 'residents', 'r1'), { weeklyPoints: increment(30) });
    batch.set(doc(db, 'houses', HOUSE, 'history', 'h1'), {
      choreTitle: 'Lavar a louça',
      residentName: 'Ana',
      pointsEarned: 30,
      completedAt: Date.now(),
    });
    await assertSucceeds(batch.commit());
  });

  test('pessoa de fora não conclui tarefa', async () => {
    const db = dbOf('caio');
    await assertFails(updateDoc(doc(db, 'houses', HOUSE, 'chores', 'c1'), { isCompleted: true }));
    await assertFails(updateDoc(doc(db, 'houses', HOUSE, 'residents', 'r1'), { weeklyPoints: increment(30) }));
  });
});

describe('códigos de convite', () => {
  test('pessoa de fora não lista inviteCodes, mas faz get de um código', async () => {
    const db = dbOf('caio');
    await assertFails(getDocs(collection(db, 'inviteCodes')));
    await assertSucceeds(getDoc(doc(db, 'inviteCodes', CODE)));
  });

  test('código de convite não muda depois de criado', async () => {
    await assertFails(updateDoc(doc(dbOf('ana'), 'inviteCodes', CODE), { houseId: 'outra' }));
  });
});

describe('perfil', () => {
  test('ninguém lê users/{outro uid}', async () => {
    await assertFails(getDoc(doc(dbOf('caio'), 'users', 'ana')));
    await assertFails(setDoc(doc(dbOf('caio'), 'users', 'ana'), { name: 'Caio' }));
  });

  test('cada pessoa lê e escreve o próprio perfil', async () => {
    const db = dbOf('ana');
    await assertSucceeds(getDoc(doc(db, 'users', 'ana')));
    await assertSucceeds(updateDoc(doc(db, 'users', 'ana'), { houseId: null }));
  });
});

describe('apagar casa', () => {
  test('dono da casa apaga a casa e o código de convite', async () => {
    const db = dbOf('ana');
    const batch = writeBatch(db);
    batch.delete(doc(db, 'houses', HOUSE, 'chores', 'c1'));
    batch.delete(doc(db, 'houses', HOUSE, 'residents', 'r1'));
    batch.delete(doc(db, 'houses', HOUSE, 'residents', 'r2'));
    batch.delete(doc(db, 'houses', HOUSE, 'weeks', 'w1'));
    batch.delete(doc(db, 'houses', HOUSE, 'members', 'ana'));
    batch.delete(doc(db, 'houses', HOUSE));
    batch.delete(doc(db, 'inviteCodes', CODE));
    await assertSucceeds(batch.commit());
  });

  test('pessoa de fora não apaga a casa nem o código', async () => {
    const db = dbOf('caio');
    await assertFails(deleteDoc(doc(db, 'houses', HOUSE)));
    await assertFails(deleteDoc(doc(db, 'inviteCodes', CODE)));
  });
});

// Fluxos do HouseRepository (Task 4), na mesma ordem de escritas do app.
describe('fluxos do app', () => {
  // findHouseByCode: get do código → cria o próprio membro sem moradora → lê a prévia.
  async function findHouseByCode(db, uid, name) {
    const invite = await getDoc(doc(db, 'inviteCodes', CODE));
    const houseId = invite.data().houseId;
    await setDoc(doc(db, 'houses', houseId, 'members', uid), {
      name,
      residentId: null,
      code: CODE,
      joinedAt: serverTimestamp(),
    });
    await getDoc(doc(db, 'houses', houseId));
    await getDocs(collection(db, 'houses', houseId, 'residents'));
    return houseId;
  }

  test('antes de criar o membro, só o código é legível', async () => {
    const db = dbOf('bia');
    await assertSucceeds(getDoc(doc(db, 'inviteCodes', CODE)));
    await assertSucceeds(getDoc(doc(db, 'houses', HOUSE, 'members', 'bia'))); // próprio membro (inexistente)
    await assertFails(getDoc(doc(db, 'houses', HOUSE)));
    await assertFails(getDocs(collection(db, 'houses', HOUSE, 'residents')));
  });

  test('entra como moradora existente ("Sou a Paloma")', async () => {
    const db = dbOf('bia');
    await assertSucceeds(findHouseByCode(db, 'bia', 'Bia'));
    const batch = writeBatch(db);
    batch.update(doc(db, 'houses', HOUSE, 'residents', 'r2'), { uid: 'bia' });
    batch.update(doc(db, 'houses', HOUSE, 'members', 'bia'), { residentId: 'r2' });
    batch.set(doc(db, 'users', 'bia'), { name: 'Bia', email: 'bia@exemplo.com', houseId: HOUSE }, { merge: true });
    await assertSucceeds(batch.commit());
  });

  test('entra como moradora nova ("Sou nova aqui")', async () => {
    const db = dbOf('bia');
    await assertSucceeds(findHouseByCode(db, 'bia', 'Bia'));
    const batch = writeBatch(db);
    batch.set(doc(db, 'houses', HOUSE, 'residents', 'r3'), { name: 'Bia', colorHex: '#0051AF', weeklyPoints: 0, uid: 'bia' });
    batch.update(doc(db, 'houses', HOUSE, 'members', 'bia'), { residentId: 'r3' });
    batch.set(doc(db, 'users', 'bia'), { name: 'Bia', email: 'bia@exemplo.com', houseId: HOUSE }, { merge: true });
    await assertSucceeds(batch.commit());
  });

  test('membro não muda o próprio código nem joinedAt depois de entrar', async () => {
    const db = dbOf('bia');
    await findHouseByCode(db, 'bia', 'Bia');
    await assertFails(updateDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), { joinedAt: serverTimestamp() }));
    await assertFails(updateDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), { code: 'PRL-ZZ99' }));
  });

  test('desiste de entrar (cancelJoin) e perde o acesso', async () => {
    const db = dbOf('bia');
    await findHouseByCode(db, 'bia', 'Bia');
    await assertSucceeds(deleteDoc(doc(db, 'houses', HOUSE, 'members', 'bia')));
    await assertFails(getDoc(doc(db, 'houses', HOUSE)));
  });

  test('sai com outra pessoa na casa: desliga a moradora e apaga só o próprio membro', async () => {
    const db = dbOf('ana');
    await assertSucceeds(findHouseByCode(dbOf('bia'), 'bia', 'Bia'));
    await assertSucceeds(getDocs(collection(db, 'houses', HOUSE, 'members'))); // conta quem fica
    const batch = writeBatch(db);
    batch.update(doc(db, 'houses', HOUSE, 'residents', 'r1'), { uid: null });
    batch.delete(doc(db, 'houses', HOUSE, 'members', 'ana'));
    batch.set(doc(db, 'users', 'ana'), { houseId: null }, { merge: true });
    await assertSucceeds(batch.commit());
    await assertFails(getDoc(doc(db, 'houses', HOUSE)));
  });

  test('última pessoa (que não é a dona) apaga a casa e o código ao sair', async () => {
    const bia = dbOf('bia');
    await findHouseByCode(bia, 'bia', 'Bia');
    await deleteDoc(doc(dbOf('ana'), 'houses', HOUSE, 'members', 'ana')); // a dona saiu antes

    // Subcoleções primeiro (membro ainda existe), depois código, casa e membro juntos.
    const sub = writeBatch(bia);
    for (const [col, id] of [['chores', 'c1'], ['weeks', 'w1'], ['residents', 'r1'], ['residents', 'r2']]) {
      sub.delete(doc(bia, 'houses', HOUSE, col, id));
    }
    await assertSucceeds(sub.commit());
    const last = writeBatch(bia);
    last.delete(doc(bia, 'inviteCodes', CODE));
    last.delete(doc(bia, 'houses', HOUSE));
    last.delete(doc(bia, 'houses', HOUSE, 'members', 'bia'));
    last.set(doc(bia, 'users', 'bia'), { houseId: null }, { merge: true });
    await assertSucceeds(last.commit());
  });
});
