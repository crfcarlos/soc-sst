import { useState } from 'react';
import { useAuth } from '../context/AuthContext';

const OAUTH2_PROFILES = [
  { code: 'oauth2-code-admin', label: 'Administrador SST (OIDC)' },
  { code: 'oauth2-code-tecnico', label: 'Técnico em SST (OIDC)' }
];

export default function LoginPage() {
  const { loginLocal, loginOAuth2, authNotice } = useAuth();

  const [usuario, setUsuario] = useState('admin.sst');
  const [senha, setSenha] = useState('sst@2026');
  const [oauthCode, setOauthCode] = useState(OAUTH2_PROFILES[0].code);
  const [loadingLocal, setLoadingLocal] = useState(false);
  const [loadingOAuth, setLoadingOAuth] = useState(false);
  const [error, setError] = useState(null);

  const isBusy = loadingLocal || loadingOAuth;

  async function handleLocalSubmit(event) {
    event.preventDefault();
    setError(null);
    setLoadingLocal(true);

    try {
      await loginLocal(usuario, senha);
    } catch (err) {
      setError(err.message || 'Falha ao autenticar com usuário e senha.');
    } finally {
      setLoadingLocal(false);
    }
  }

  async function handleOAuth2Login() {
    setError(null);
    setLoadingOAuth(true);

    try {
      await loginOAuth2(oauthCode);
    } catch (err) {
      setError(err.message || 'Falha ao concluir autenticação OAuth2 / OIDC.');
    } finally {
      setLoadingOAuth(false);
    }
  }

  return (
    <main className="login-layout">
      <section className="login-card" aria-labelledby="login-title">
        <header className="login-header">
          <div className="brand-mark" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="26" height="26" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M12 2L4 5v6c0 5.55 3.84 10.74 8 12 4.16-1.26 8-6.45 8-12V5l-8-3z" />
              <path d="M9 12l2 2 4-4" />
            </svg>
          </div>
          <div>
            <h1 id="login-title" className="login-title">SST Operacional</h1>
            <p className="login-subtitle">Saúde e Segurança no Trabalho — ASO &amp; EPIs</p>
          </div>
        </header>

        {authNotice && !error && (
          <div className="alert alert-warning" role="status">
            {authNotice}
          </div>
        )}

        {error && (
          <div className="alert alert-error" role="alert">
            <strong>Autenticação recusada:</strong> {error}
          </div>
        )}

        <form onSubmit={handleLocalSubmit} className="form-stack" noValidate>
          <div className="field">
            <label htmlFor="usuario">Usuário</label>
            <input
              id="usuario"
              name="usuario"
              type="text"
              autoComplete="username"
              value={usuario}
              onChange={(e) => setUsuario(e.target.value)}
              placeholder="ex.: admin.sst"
              disabled={isBusy}
              required
            />
          </div>

          <div className="field">
            <label htmlFor="senha">Senha</label>
            <input
              id="senha"
              name="senha"
              type="password"
              autoComplete="current-password"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              placeholder="Digite sua senha"
              disabled={isBusy}
              required
            />
          </div>

          <button type="submit" className="btn btn-primary btn-full" disabled={isBusy}>
            {loadingLocal ? 'Autenticando...' : 'Entrar com usuário e senha'}
          </button>

          <p className="helper-note">
            Demo local: <code>admin.sst</code> / <code>sst@2026</code> ou <code>tecnico.sst</code> / <code>tecnico@2026</code>
          </p>
        </form>

        <div className="divider">
          <span>ou acesse via OAuth2 / OIDC</span>
        </div>

        <div className="oauth-box">
          <div className="field">
            <label htmlFor="oauth-profile">Perfil simulado do provedor OIDC</label>
            <select
              id="oauth-profile"
              value={oauthCode}
              onChange={(e) => setOauthCode(e.target.value)}
              disabled={isBusy}
            >
              {OAUTH2_PROFILES.map((item) => (
                <option key={item.code} value={item.code}>
                  {item.label} ({item.code})
                </option>
              ))}
            </select>
          </div>

          <button
            type="button"
            className="btn btn-outline btn-full"
            onClick={handleOAuth2Login}
            disabled={isBusy}
          >
            {loadingOAuth ? 'Validando callback OAuth2...' : 'Entrar com OAuth2'}
          </button>
        </div>
      </section>
    </main>
  );
}
