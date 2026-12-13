// Testes das regras do Firestore (firestore.rules) no emulador.
// Rodar a partir desta pasta:
//   npx firebase emulators:exec --only firestore --project demo-parlee "node --test"
import assert from 'node:assert/strict';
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
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  writeBatch,
} from 'firebase/firestore';

const HOUSE = 'casa1';
// Código antigo (4 caracteres): continua valendo até a dona trocar. Os novos têm 8.
const CODE = 'PRL-AB23';
const NEW_CODE = 'PRL-CD45EF67';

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
      inviteCode: NEW_CODE,
      ownerUid: 'bia',
      currentWeekId: 'w1',
      createdAt: serverTimestamp(),
    });
    batch.set(doc(db, 'houses', 'casa2', 'members', 'bia'), {
      name: 'Bia',
      residentId: 'r1',
      code: NEW_CODE,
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
    batch.set(doc(db, 'inviteCodes', NEW_CODE), { houseId: 'casa2' });
    batch.set(doc(db, 'users', 'bia'), { name: 'Bia', email: 'bia@exemplo.com', houseId: 'casa2' });
    await assertSucceeds(batch.commit());
  });

  test('ninguém cria casa em nome de outra pessoa', async () => {
    const db = dbOf('bia');
    await assertFails(
      setDoc(doc(db, 'houses', 'casa2'), { name: 'Casa', inviteCode: NEW_CODE, ownerUid: 'ana' }),
    );
  });

  test('casa nova não usa mais o código curto de 4 caracteres', async () => {
    const db = dbOf('bia');
    await assertFails(setDoc(doc(db, 'houses', 'casa2'), { name: 'Casa', inviteCode: 'PRL-CD45', ownerUid: 'bia' }));
    await assertSucceeds(setDoc(doc(db, 'houses', 'casa2'), { name: 'Casa', inviteCode: NEW_CODE, ownerUid: 'bia' }));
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

  test('membro que não é a dona não apaga a casa nem o código', async () => {
    const bia = dbOf('bia');
    await findHouseByCode(bia, 'bia', 'Bia');
    await assertFails(deleteDoc(doc(bia, 'houses', HOUSE)));
    await assertFails(deleteDoc(doc(bia, 'inviteCodes', CODE)));
    const last = writeBatch(bia);
    last.delete(doc(bia, 'inviteCodes', CODE));
    last.delete(doc(bia, 'houses', HOUSE));
    last.delete(doc(bia, 'houses', HOUSE, 'members', 'bia'));
    await assertFails(last.commit());
  });

  test('a dona sai com outra pessoa na casa e passa a posse para ela', async () => {
    await assertSucceeds(findHouseByCode(dbOf('bia'), 'bia', 'Bia'));
    const db = dbOf('ana');
    const batch = writeBatch(db);
    batch.update(doc(db, 'houses', HOUSE), { ownerUid: 'bia' });
    batch.update(doc(db, 'houses', HOUSE, 'residents', 'r1'), { uid: null });
    batch.delete(doc(db, 'houses', HOUSE, 'members', 'ana'));
    batch.set(doc(db, 'users', 'ana'), { houseId: null }, { merge: true });
    await assertSucceeds(batch.commit());
    // A nova dona é quem pode apagar a casa depois.
    await assertSucceeds(deleteDoc(doc(dbOf('bia'), 'houses', HOUSE)));
  });

  test('ninguém passa a posse para quem não é membro, e só a dona passa', async () => {
    await findHouseByCode(dbOf('bia'), 'bia', 'Bia');
    await assertFails(updateDoc(doc(dbOf('ana'), 'houses', HOUSE), { ownerUid: 'caio' }));
    await assertFails(updateDoc(doc(dbOf('bia'), 'houses', HOUSE), { ownerUid: 'bia' }));
  });

  test('a dona, última pessoa, apaga junto o membro provisório de quem desistiu sem rede', async () => {
    await findHouseByCode(dbOf('bia'), 'bia', 'Bia'); // Bia digitou o código e não escolheu moradora
    const db = dbOf('ana');
    const last = writeBatch(db);
    last.delete(doc(db, 'houses', HOUSE, 'members', 'bia'));
    last.delete(doc(db, 'inviteCodes', CODE));
    last.delete(doc(db, 'houses', HOUSE));
    last.delete(doc(db, 'houses', HOUSE, 'members', 'ana'));
    await assertSucceeds(last.commit());
    await assertFails(getDoc(doc(dbOf('bia'), 'houses', HOUSE, 'chores', 'c1')));
  });

  test('a dona, última pessoa, apaga a casa e o código ao sair', async () => {
    const db = dbOf('ana');
    // Subcoleções primeiro (membro ainda existe), depois código, casa e membro juntos.
    const sub = writeBatch(db);
    for (const [col, id] of [['chores', 'c1'], ['weeks', 'w1'], ['residents', 'r1'], ['residents', 'r2']]) {
      sub.delete(doc(db, 'houses', HOUSE, col, id));
    }
    await assertSucceeds(sub.commit());
    const last = writeBatch(db);
    last.delete(doc(db, 'inviteCodes', CODE));
    last.delete(doc(db, 'houses', HOUSE));
    last.delete(doc(db, 'houses', HOUSE, 'members', 'ana'));
    last.set(doc(db, 'users', 'ana'), { houseId: null }, { merge: true });
    await assertSucceeds(last.commit());
  });
});

// Dona administra a casa (I2): tira alguém e troca o código vazado.
describe('dona administra a casa', () => {
  beforeEach(async () => {
    await env.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await setDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), { name: 'Bia', residentId: 'r2', code: CODE });
      await updateDoc(doc(db, 'houses', HOUSE, 'residents', 'r2'), { uid: 'bia' });
    });
  });

  function rotate(db, from, to) {
    const batch = writeBatch(db);
    batch.set(doc(db, 'inviteCodes', to), { houseId: HOUSE });
    batch.update(doc(db, 'houses', HOUSE), { inviteCode: to });
    batch.delete(doc(db, 'inviteCodes', from));
    return batch.commit();
  }

  test('dona remove alguém da casa e essa pessoa perde o acesso', async () => {
    const db = dbOf('ana');
    const batch = writeBatch(db);
    batch.update(doc(db, 'houses', HOUSE, 'residents', 'r2'), { uid: null });
    batch.delete(doc(db, 'houses', HOUSE, 'members', 'bia'));
    await assertSucceeds(batch.commit());
    await assertFails(getDoc(doc(dbOf('bia'), 'houses', HOUSE)));
  });

  test('quem não é a dona não remove outra pessoa', async () => {
    await assertFails(deleteDoc(doc(dbOf('bia'), 'houses', HOUSE, 'members', 'ana')));
    await assertFails(deleteDoc(doc(dbOf('caio'), 'houses', HOUSE, 'members', 'bia')));
  });

  test('dona troca o código: o antigo para de valer e o novo entra', async () => {
    await assertSucceeds(rotate(dbOf('ana'), CODE, NEW_CODE));
    const caio = dbOf('caio');
    assert.equal((await getDoc(doc(caio, 'inviteCodes', CODE))).exists(), false);
    await assertFails(setDoc(doc(caio, 'houses', HOUSE, 'members', 'caio'), { name: 'Caio', residentId: null, code: CODE }));
    await assertSucceeds(setDoc(doc(caio, 'houses', HOUSE, 'members', 'caio'), { name: 'Caio', residentId: null, code: NEW_CODE }));
  });

  test('trocar o código exige criar o novo e apagar o antigo no mesmo lote', async () => {
    const db = dbOf('ana');
    const keepOld = writeBatch(db);
    keepOld.set(doc(db, 'inviteCodes', NEW_CODE), { houseId: HOUSE });
    keepOld.update(doc(db, 'houses', HOUSE), { inviteCode: NEW_CODE });
    await assertFails(keepOld.commit());
    await assertFails(updateDoc(doc(db, 'houses', HOUSE), { inviteCode: NEW_CODE }));
    await assertFails(rotate(db, CODE, 'PRL-CD45')); // código curto não é mais criado
  });

  test('quem não é a dona não troca o código', async () => {
    await assertFails(rotate(dbOf('bia'), CODE, NEW_CODE));
  });
});

describe('placar e semana (ParleeRepository)', () => {
  // Paloma (r2) com conta da Bia, para ter duas pessoas na casa.
  beforeEach(async () => {
    await env.withSecurityRulesDisabled(async (ctx) => {
      const db = ctx.firestore();
      await setDoc(doc(db, 'houses', HOUSE, 'members', 'bia'), { name: 'Bia', residentId: 'r2', code: CODE });
      await updateDoc(doc(db, 'houses', HOUSE, 'residents', 'r2'), { uid: 'bia' });
      await setDoc(doc(db, 'houses', HOUSE, 'chores', 'c2'), {
        title: 'Varrer o quintal',
        effortPoints: 40,
        isOutdoor: true,
        assignedResidentId: 'r2',
        isCompleted: false,
        aiJustification: null,
      });
    });
  });

  function completeBatch(db, choreId, residentId, points, historyId) {
    const batch = writeBatch(db);
    batch.update(doc(db, 'houses', HOUSE, 'chores', choreId), { isCompleted: true });
    batch.update(doc(db, 'houses', HOUSE, 'residents', residentId), { weeklyPoints: increment(points) });
    batch.set(doc(db, 'houses', HOUSE, 'history', historyId), {
      choreTitle: choreId, residentName: residentId, pointsEarned: points, completedAt: Date.now(),
    });
    return batch.commit();
  }

  test('duas pessoas concluem ao mesmo tempo: os pontos das duas entram', async () => {
    const ana = dbOf('ana');
    const bia = dbOf('bia');
    // As duas concluem tarefas da mesma moradora ao mesmo tempo (incremento atômico, sem ler antes).
    await assertSucceeds(Promise.all([
      completeBatch(ana, 'c1', 'r1', 30, 'h1'),
      completeBatch(bia, 'c2', 'r1', 40, 'h2'),
    ]));
    const r1 = await getDoc(doc(ana, 'houses', HOUSE, 'residents', 'r1'));
    if (r1.data().weeklyPoints !== 70) throw new Error(`esperava 70 pontos, veio ${r1.data().weeklyPoints}`);
  });

  test('reabrir tarefa tira os pontos e apaga a entrada do histórico', async () => {
    const ana = dbOf('ana');
    await completeBatch(ana, 'c1', 'r1', 30, 'h1');
    const batch = writeBatch(ana);
    batch.update(doc(ana, 'houses', HOUSE, 'chores', 'c1'), { isCompleted: false });
    batch.update(doc(ana, 'houses', HOUSE, 'residents', 'r1'), { weeklyPoints: increment(-30) });
    batch.delete(doc(ana, 'houses', HOUSE, 'history', 'h1'));
    await assertSucceeds(batch.commit());
  });

  test('reabrir tarefa reatribuída desconta de quem ganhou (completedBy)', async () => {
    const ana = dbOf('ana');
    // Ana conclui a c1 como r1 (completedBy), depois a tarefa vai para a Paloma (r2).
    const done = writeBatch(ana);
    done.update(doc(ana, 'houses', HOUSE, 'chores', 'c1'), { isCompleted: true, completedBy: 'r1' });
    done.update(doc(ana, 'houses', HOUSE, 'residents', 'r1'), { weeklyPoints: increment(30) });
    await assertSucceeds(done.commit());
    await assertSucceeds(updateDoc(doc(ana, 'houses', HOUSE, 'chores', 'c1'), { assignedResidentId: 'r2' }));

    const reopen = writeBatch(ana);
    reopen.update(doc(ana, 'houses', HOUSE, 'chores', 'c1'), { isCompleted: false, completedBy: null });
    reopen.update(doc(ana, 'houses', HOUSE, 'residents', 'r1'), { weeklyPoints: increment(-30) });
    await assertSucceeds(reopen.commit());
    const r1 = await getDoc(doc(ana, 'houses', HOUSE, 'residents', 'r1'));
    const r2 = await getDoc(doc(ana, 'houses', HOUSE, 'residents', 'r2'));
    if (r1.data().weeklyPoints !== 0) throw new Error(`r1 devia voltar a 0, veio ${r1.data().weeklyPoints}`);
    if ((r2.data().weeklyPoints ?? 0) !== 0) throw new Error(`r2 não ganhou e não devia perder, veio ${r2.data().weeklyPoints}`);
  });

  test('depois de fechar, zera moradora criada durante o fechamento', async () => {
    const bia = dbOf('bia');
    // Moradora nova que pontuou entre a leitura das listas e o commit: lote logo depois do fechamento.
    await assertSucceeds(setDoc(doc(bia, 'houses', HOUSE, 'residents', 'r9'), {
      name: 'Cris', colorHex: '#FFB74D', weeklyPoints: 15, uid: null,
    }));
    const sweep = writeBatch(bia);
    sweep.update(doc(bia, 'houses', HOUSE, 'residents', 'r9'), { weeklyPoints: 0 });
    sweep.update(doc(bia, 'houses', HOUSE, 'chores', 'c2'), { isCompleted: false, completedBy: null });
    await assertSucceeds(sweep.commit());
  });

  test('fecha a semana numa transação e aponta currentWeekId para a próxima', async () => {
    const bia = dbOf('bia'); // não é a dona: qualquer membro fecha
    await completeBatch(bia, 'c2', 'r2', 40, 'h1');
    await assertSucceeds(runTransaction(bia, async (tx) => {
      const house = await tx.get(doc(bia, 'houses', HOUSE));
      const weekId = house.data().currentWeekId;
      await tx.get(doc(bia, 'houses', HOUSE, 'weeks', weekId));
      await tx.get(doc(bia, 'houses', HOUSE, 'residents', 'r1'));
      await tx.get(doc(bia, 'houses', HOUSE, 'residents', 'r2'));
      tx.set(doc(bia, 'houses', HOUSE, 'weeks', weekId), {
        prize: 'Pizza', startedAt: 1, closedAt: 2, outcome: 'NO_PRIZE', winnerNames: null, payerNames: null,
        leaderPoints: 40, gapPoints: 40, message: 'Fica para a próxima.', isPaid: false,
      });
      tx.update(doc(bia, 'houses', HOUSE, 'residents', 'r1'), { weeklyPoints: 0 });
      tx.update(doc(bia, 'houses', HOUSE, 'residents', 'r2'), { weeklyPoints: 0 });
      tx.update(doc(bia, 'houses', HOUSE, 'chores', 'c2'), { isCompleted: false });
      tx.set(doc(bia, 'houses', HOUSE, 'weeks', 'w2'), { prize: 'Pizza', startedAt: 2, closedAt: null, isPaid: false });
      tx.update(doc(bia, 'houses', HOUSE), { currentWeekId: 'w2' });
    }));
  });

  test('pessoa de fora não fecha a semana', async () => {
    const caio = dbOf('caio');
    await assertFails(updateDoc(doc(caio, 'houses', HOUSE), { currentWeekId: 'w2' }));
    await assertFails(setDoc(doc(caio, 'houses', HOUSE, 'weeks', 'w2'), { prize: '', startedAt: 2, isPaid: false }));
  });
});
