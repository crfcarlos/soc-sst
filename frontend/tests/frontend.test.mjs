import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';

import {
  formatDate,
  formatDateTime,
  resolveEpiLabel
} from '../src/utils/formatters.js';
import {
  ApiError,
  clearAuthSession,
  getAuthSession,
  onUnauthorized,
  setAuthSession,
  sstApi
} from '../src/services/api.js';

const EPIS_MOCK_DB = [
  {
    id: '22222222-2222-2222-2222-222222222201',
    codigo: 'EPI-CAP-01',
    descricao: 'Capacete de Segurança Classe B',
    ca: 'CA-31469',
    ativo: true
  }
];

function createMemoryStorage() {
  const store = new Map();
  return {
    getItem: (k) => (store.has(k) ? store.get(k) : null),
    setItem: (k, v) => store.set(k, String(v)),
    removeItem: (k) => store.delete(k)
  };
}

describe('Formatadores do frontend SST', () => {
  it('formata data ISO YYYY-MM-DD para DD/MM/AAAA', () => {
    assert.equal(formatDate('2027-07-30'), '30/07/2027');
    assert.equal(formatDate(null), '—');
  });

  it('formata LocalDateTime com nanossegundos do Java sem retornar Invalid Date', () => {
    const formatted = formatDateTime('2026-11-30T17:02:14.081534035');
    assert.ok(formatted.includes('30/11/2026'), `Esperado data pt-BR, recebido: ${formatted}`);
    assert.notEqual(formatted, 'Invalid Date');
  });

  it('resolve descrição de EPI dinamicamente pela lista do MySQL e preserva UUID desconhecido', () => {
    const known = resolveEpiLabel(EPIS_MOCK_DB[0].id, EPIS_MOCK_DB);
    assert.ok(known.includes('EPI-CAP-01'));
    assert.ok(known.includes('CA-31469'));

    const customUuid = '99999999-9999-9999-9999-999999999999';
    assert.equal(resolveEpiLabel(customUuid, EPIS_MOCK_DB), customUuid);
  });
});

describe('Serviço HTTP centralizado (sstApi)', () => {
  const originalFetch = globalThis.fetch;

  beforeEach(() => {
    globalThis.sessionStorage = createMemoryStorage();
    clearAuthSession();
    onUnauthorized(null);
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
    clearAuthSession();
    onUnauthorized(null);
  });

  it('envia login local para POST /auth/login sem cabeçalho Authorization', async () => {
    let captured;
    globalThis.fetch = async (url, options) => {
      captured = { url, options };
      return new Response(
        JSON.stringify({ accessToken: 'jwt-123', tokenType: 'Bearer', subject: 'admin.sst' }),
        { status: 200, headers: { 'content-type': 'application/json' } }
      );
    };

    const res = await sstApi.loginLocal('admin.sst', 'sst@2026');
    assert.equal(res.accessToken, 'jwt-123');
    assert.ok(captured.url.endsWith('/auth/login'));
    assert.equal(captured.options.method, 'POST');
    assert.equal(captured.options.headers.Authorization, undefined);
  });

  it('anexa Authorization: Bearer <token> automaticamente em consultas e entregas de EPI', async () => {
    setAuthSession({ accessToken: 'meu-jwt-rs256', subject: 'admin.sst' });
    assert.equal(getAuthSession().accessToken, 'meu-jwt-rs256');

    const calls = [];
    globalThis.fetch = async (url, options) => {
      calls.push({ url, options });
      return new Response(JSON.stringify({ matricula: 'MAT-1001', statusAso: 'VALIDO', apto: true }), {
        status: 200,
        headers: { 'content-type': 'application/json' }
      });
    };

    await sstApi.consultarColaborador('MAT-1001');
    await sstApi.registrarEntregaEpi('MAT-1001', EPIS_MOCK_DB[0].id);
    await sstApi.listarEntregasEpi('MAT-1001');

    assert.equal(calls.length, 3);
    for (const c of calls) {
      assert.equal(c.options.headers.Authorization, 'Bearer meu-jwt-rs256');
    }
    assert.ok(calls[0].url.endsWith('/colaboradores/MAT-1001'));
    assert.ok(calls[1].url.endsWith('/epis/entregas'));
    assert.equal(calls[1].options.method, 'POST');
    assert.ok(calls[2].url.endsWith('/epis/entregas/MAT-1001'));
  });

  it('lança ApiError com status 422 e código ASO_VENCIDO em bloqueio de entrega', async () => {
    setAuthSession({ accessToken: 'meu-jwt-rs256' });
    globalThis.fetch = async () =>
      new Response(
        JSON.stringify({
          status: 422,
          code: 'ASO_VENCIDO',
          message: "Colaborador de matrícula 'MAT-1002' possui ASO vencido desde 2026-11-15."
        }),
        { status: 422, headers: { 'content-type': 'application/json' } }
      );

    await assert.rejects(
      () => sstApi.registrarEntregaEpi('MAT-1002', EPIS_MOCK_DB[0].id),
      (err) => {
        assert.ok(err instanceof ApiError);
        assert.equal(err.status, 422);
        assert.equal(err.code, 'ASO_VENCIDO');
        assert.ok(err.message.includes('MAT-1002'));
        return true;
      }
    );
  });

  it('aciona handler onUnauthorized ao receber HTTP 401 em rota protegida', async () => {
    setAuthSession({ accessToken: 'token-expirado' });
    let unauthorizedCalled = false;
    onUnauthorized(() => {
      unauthorizedCalled = true;
    });

    globalThis.fetch = async () =>
      new Response(
        JSON.stringify({ status: 401, code: 'NAO_AUTENTICADO', message: 'Token JWT ausente ou inválido.' }),
        { status: 401, headers: { 'content-type': 'application/json' } }
      );

    await assert.rejects(() => sstApi.consultarColaborador('MAT-1001'), ApiError);
    assert.equal(unauthorizedCalled, true);
  });

  it('executa CRUD completo de colaboradores (listar, criar, atualizar e inativar)', async () => {
    setAuthSession({ accessToken: 'jwt-admin', roles: ['SST_ADMIN', 'SST_USER'] });
    const calls = [];

    globalThis.fetch = async (url, options) => {
      calls.push({ url, method: options.method });
      if (options.method === 'GET' && url.includes('/colaboradores?apenasAtivos=true')) {
        return new Response(JSON.stringify([{ matricula: 'MAT-1001', ativo: true }]), {
          status: 200,
          headers: { 'content-type': 'application/json' }
        });
      }
      if (options.method === 'POST') {
        return new Response(
          JSON.stringify({ matricula: 'MAT-5001', nome: 'Roberto Silva', statusAso: 'VALIDO', ativo: true }),
          { status: 201, headers: { 'content-type': 'application/json' } }
        );
      }
      if (options.method === 'PUT') {
        return new Response(
          JSON.stringify({ matricula: 'MAT-5001', nome: 'Roberto S. Jr', statusAso: 'VALIDO', ativo: true }),
          { status: 200, headers: { 'content-type': 'application/json' } }
        );
      }
      if (options.method === 'DELETE') {
        return new Response(
          JSON.stringify({ matricula: 'MAT-5001', ativo: false, apto: false }),
          { status: 200, headers: { 'content-type': 'application/json' } }
        );
      }
      return new Response(
        JSON.stringify({ matricula: 'MAT-5001', ativo: true, apto: true }),
        { status: 200, headers: { 'content-type': 'application/json' } }
      );
    };

    const ativos = await sstApi.listarColaboradores({ apenasAtivos: true });
    assert.equal(ativos.length, 1);

    const criado = await sstApi.criarColaborador({
      matricula: 'MAT-5001',
      nome: 'Roberto Silva',
      cargo: 'Soldador',
      dataValidadeAso: '2027-12-01',
      ativo: true
    });
    assert.equal(criado.matricula, 'MAT-5001');

    const atualizado = await sstApi.atualizarColaborador('MAT-5001', {
      nome: 'Roberto S. Jr',
      cargo: 'Soldador Sênior',
      dataValidadeAso: '2028-01-01',
      ativo: true
    });
    assert.equal(atualizado.nome, 'Roberto S. Jr');

    const inativado = await sstApi.inativarColaborador('MAT-5001');
    assert.equal(inativado.ativo, false);

    const reativado = await sstApi.reativarColaborador('MAT-5001');
    assert.equal(reativado.ativo, true);

    assert.deepEqual(calls.map((c) => c.method), ['GET', 'POST', 'PUT', 'DELETE', 'PATCH']);
    assert.ok(calls[4].url.endsWith('/colaboradores/MAT-5001/reativar'));
  });

  it('executa CRUD completo de EPIs (listar, criar, atualizar, inativar e reativar)', async () => {
    setAuthSession({ accessToken: 'jwt-admin', roles: ['SST_ADMIN', 'SST_USER'] });
    const epiId = '44444444-4444-4444-4444-444444444401';
    const calls = [];

    globalThis.fetch = async (url, options) => {
      calls.push({ url, method: options.method, body: options.body ? JSON.parse(options.body) : null });
      if (options.method === 'GET') {
        return new Response(JSON.stringify(EPIS_MOCK_DB), {
          status: 200,
          headers: { 'content-type': 'application/json' }
        });
      }
      if (options.method === 'POST') {
        return new Response(
          JSON.stringify({ id: epiId, codigo: 'EPI-BOT-01', descricao: 'Botina', ca: 'CA-41200', ativo: true }),
          { status: 201, headers: { 'content-type': 'application/json' } }
        );
      }
      if (options.method === 'PUT') {
        return new Response(
          JSON.stringify({ id: epiId, codigo: 'EPI-BOT-01', descricao: 'Botina Nova', ca: 'CA-41201', ativo: true }),
          { status: 200, headers: { 'content-type': 'application/json' } }
        );
      }
      if (options.method === 'DELETE') {
        return new Response(
          JSON.stringify({ id: epiId, codigo: 'EPI-BOT-01', ativo: false }),
          { status: 200, headers: { 'content-type': 'application/json' } }
        );
      }
      return new Response(
        JSON.stringify({ id: epiId, codigo: 'EPI-BOT-01', ativo: true }),
        { status: 200, headers: { 'content-type': 'application/json' } }
      );
    };

    const lista = await sstApi.listarEpis();
    assert.equal(lista.length, 1);

    const criado = await sstApi.criarEpi({ codigo: 'EPI-BOT-01', descricao: 'Botina', ca: 'CA-41200' });
    assert.equal(criado.id, epiId);

    const atualizado = await sstApi.atualizarEpi(epiId, { descricao: 'Botina Nova', ca: 'CA-41201' });
    assert.equal(atualizado.descricao, 'Botina Nova');
    assert.equal(calls[2].body.ativo, undefined);

    const inativado = await sstApi.inativarEpi(epiId);
    assert.equal(inativado.ativo, false);

    const reativado = await sstApi.reativarEpi(epiId);
    assert.equal(reativado.ativo, true);

    assert.deepEqual(calls.map((c) => c.method), ['GET', 'POST', 'PUT', 'DELETE', 'PATCH']);
    assert.ok(calls[4].url.endsWith(`/epis/${epiId}/reativar`));
  });

  it('lança ApiError 409 ao duplicar código de EPI e 403 quando SST_USER tenta inativar', async () => {
    setAuthSession({ accessToken: 'jwt-tecnico', roles: ['SST_USER'] });

    globalThis.fetch = async (_url, options) => {
      if (options.method === 'POST') {
        return new Response(
          JSON.stringify({ status: 409, code: 'EPI_JA_EXISTE', message: 'Código de EPI já cadastrado.' }),
          { status: 409, headers: { 'content-type': 'application/json' } }
        );
      }
      return new Response(
        JSON.stringify({ status: 403, code: 'ACESSO_NEGADO', message: 'Apenas SST_ADMIN pode inativar.' }),
        { status: 403, headers: { 'content-type': 'application/json' } }
      );
    };

    await assert.rejects(
      () => sstApi.criarEpi({ codigo: 'EPI-CAP-01', descricao: 'Dup', ca: 'CA-1' }),
      (err) => err instanceof ApiError && err.status === 409 && err.code === 'EPI_JA_EXISTE'
    );

    await assert.rejects(
      () => sstApi.inativarEpi(EPIS_MOCK_DB[0].id),
      (err) => err instanceof ApiError && err.status === 403 && err.code === 'ACESSO_NEGADO'
    );
  });
});
