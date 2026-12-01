const STORAGE_KEY = 'sst_auth_session';
const DEFAULT_API_URL = 'http://localhost:8080/sst-api/api';

const viteEnv = (typeof import.meta !== 'undefined' && import.meta.env) || {};

// Em desenvolvimento sem VITE_API_URL definida, usa '/api' via proxy do Vite (sem CORS).
// Se VITE_API_URL estiver definida (ou em build de produção), usa a URL configurada.
export const API_BASE_URL = (
  viteEnv.VITE_API_URL ||
  (viteEnv.DEV ? '/api' : DEFAULT_API_URL)
).replace(/\/+$/, '');

let inMemorySession = loadStoredSession();
let unauthorizedHandler = null;

export class ApiError extends Error {
  constructor(message, { status = 0, code = 'ERRO_DESCONHECIDO', details = null } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.details = details;
  }
}

function getStorage() {
  try {
    if (typeof globalThis !== 'undefined' && globalThis.sessionStorage) {
      return globalThis.sessionStorage;
    }
  } catch {
    // Fallback em memória
  }
  return null;
}

function loadStoredSession() {
  try {
    const storage = getStorage();
    if (!storage) return null;
    const raw = storage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed?.accessToken) return null;
    if (parsed.expiresAt && new Date(parsed.expiresAt).getTime() <= Date.now()) {
      storage.removeItem(STORAGE_KEY);
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}

export function getAuthSession() {
  return inMemorySession;
}

export function setAuthSession(session) {
  inMemorySession = session;
  try {
    const storage = getStorage();
    if (!storage) return;
    if (session) {
      storage.setItem(STORAGE_KEY, JSON.stringify(session));
    } else {
      storage.removeItem(STORAGE_KEY);
    }
  } catch {
    // Caso sessionStorage esteja indisponível, mantém sessão apenas em memória
  }
}

export function clearAuthSession() {
  setAuthSession(null);
}

export function onUnauthorized(handler) {
  unauthorizedHandler = handler;
}

async function request(path, { method = 'GET', body = null, auth = true } = {}) {
  const headers = {
    Accept: 'application/json'
  };

  if (body !== null) {
    headers['Content-Type'] = 'application/json';
  }

  if (auth && inMemorySession?.accessToken) {
    headers.Authorization = `Bearer ${inMemorySession.accessToken}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers,
      body: body !== null ? JSON.stringify(body) : undefined
    });
  } catch {
    throw new ApiError(
      'Não foi possível conectar ao servidor WildFly. Verifique se o backend está em execução na porta 8080.',
      { status: 0, code: 'ERRO_CONEXAO' }
    );
  }

  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get('content-type') || '';
  const payload = contentType.includes('application/json')
    ? await response.json().catch(() => null)
    : await response.text().catch(() => null);

  if (!response.ok) {
    if (response.status === 401 && auth && typeof unauthorizedHandler === 'function') {
      unauthorizedHandler();
    }

    const message =
      (payload && typeof payload === 'object' && payload.message) ||
      (typeof payload === 'string' && payload.trim()) ||
      `Erro HTTP ${response.status} ao comunicar com a API.`;

    const code =
      (payload && typeof payload === 'object' && payload.code) ||
      `HTTP_${response.status}`;

    throw new ApiError(message, {
      status: response.status,
      code,
      details: payload
    });
  }

  return payload;
}

export const sstApi = {
  loginLocal(usuario, senha) {
    return request('/auth/login', {
      method: 'POST',
      auth: false,
      body: { usuario, senha }
    });
  },

  loginOAuth2Callback({ code, redirectUri, idToken = null }) {
    return request('/auth/oauth2/callback', {
      method: 'POST',
      auth: false,
      body: { code, redirectUri, idToken }
    });
  },

  listarColaboradores({ apenasAtivos = null } = {}) {
    const query = apenasAtivos === null ? '' : `?apenasAtivos=${apenasAtivos}`;
    return request(`/colaboradores${query}`, { method: 'GET' });
  },

  consultarColaborador(matricula, { exigirApto = false } = {}) {
    const encoded = encodeURIComponent(matricula.trim());
    const query = exigirApto ? '?exigirApto=true' : '';
    return request(`/colaboradores/${encoded}${query}`, { method: 'GET' });
  },

  criarColaborador({ matricula, nome, cargo, dataValidadeAso, ativo = true }) {
    return request('/colaboradores', {
      method: 'POST',
      body: {
        matricula: matricula.trim(),
        nome: nome.trim(),
        cargo: cargo.trim(),
        dataValidadeAso,
        ativo: Boolean(ativo)
      }
    });
  },

  atualizarColaborador(matricula, { nome, cargo, dataValidadeAso, ativo }) {
    const encoded = encodeURIComponent(matricula.trim());
    return request(`/colaboradores/${encoded}`, {
      method: 'PUT',
      body: {
        nome: nome.trim(),
        cargo: cargo.trim(),
        dataValidadeAso,
        ativo: Boolean(ativo)
      }
    });
  },

  inativarColaborador(matricula) {
    const encoded = encodeURIComponent(matricula.trim());
    return request(`/colaboradores/${encoded}`, { method: 'DELETE' });
  },

  reativarColaborador(matricula) {
    const encoded = encodeURIComponent(matricula.trim());
    return request(`/colaboradores/${encoded}/reativar`, { method: 'PATCH' });
  },

  listarEpis({ apenasAtivos = null } = {}) {
    const query = apenasAtivos === null ? '' : `?apenasAtivos=${apenasAtivos}`;
    return request(`/epis${query}`, { method: 'GET' });
  },

  criarEpi({ codigo, descricao, ca, ativo = true }) {
    return request('/epis', {
      method: 'POST',
      body: {
        codigo: codigo.trim(),
        descricao: descricao.trim(),
        ca: ca.trim(),
        ativo: Boolean(ativo)
      }
    });
  },

  atualizarEpi(id, { descricao, ca }) {
    const encoded = encodeURIComponent(id.trim());
    return request(`/epis/${encoded}`, {
      method: 'PUT',
      body: {
        descricao: descricao.trim(),
        ca: ca.trim()
      }
    });
  },

  inativarEpi(id) {
    const encoded = encodeURIComponent(id.trim());
    return request(`/epis/${encoded}`, { method: 'DELETE' });
  },

  reativarEpi(id) {
    const encoded = encodeURIComponent(id.trim());
    return request(`/epis/${encoded}/reativar`, { method: 'PATCH' });
  },

  registrarEntregaEpi(matriculaColaborador, epiId) {
    return request('/epis/entregas', {
      method: 'POST',
      body: {
        matriculaColaborador: matriculaColaborador.trim(),
        epiId: epiId.trim()
      }
    });
  },

  listarEntregasEpi(matricula) {
    const encoded = encodeURIComponent(matricula.trim());
    return request(`/epis/entregas/${encoded}`, { method: 'GET' });
  }
};
