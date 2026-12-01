import { useState } from 'react';
import { sstApi } from '../services/api';
import { formatDate } from '../utils/formatters';

export default function ConsultaAptidaoSection({ colaboradores, onIrParaEntrega }) {
  const [matriculaBusca, setMatriculaBusca] = useState(colaboradores[0]?.matricula || 'MAT-1001');
  const [colaborador, setColaborador] = useState(null);
  const [buscando, setBuscando] = useState(false);
  const [erroBusca, setErroBusca] = useState(null);

  async function executarConsulta(matriculaAlvo) {
    const clean = (matriculaAlvo || '').trim();
    if (!clean) {
      setErroBusca('Informe uma matrícula para consultar.');
      return;
    }

    setBuscando(true);
    setErroBusca(null);

    try {
      const dados = await sstApi.consultarColaborador(clean);
      setColaborador(dados);
      setMatriculaBusca(dados.matricula);
    } catch (err) {
      setColaborador(null);
      setErroBusca(err.status ? `[HTTP ${err.status}] ${err.message}` : err.message);
    } finally {
      setBuscando(false);
    }
  }

  function handleSubmit(event) {
    event.preventDefault();
    executarConsulta(matriculaBusca);
  }

  const isAsoValido = colaborador?.statusAso === 'VALIDO';

  return (
    <section className="card" aria-labelledby="consulta-title">
      <div className="card-header">
        <div>
          <h1 id="consulta-title" className="page-title">Consulta Direta por Matrícula e Aptidão</h1>
          <p className="card-desc">
            Consulta em tempo real via <code>GET /api/colaboradores/{'{matricula}'}</code> com aceleração em cache Redis para verificação rápida de ASO e aptidão ocupacional.
          </p>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="search-row">
        <div className="field field-grow">
          <label htmlFor="matricula-busca" className="sr-only">Matrícula do colaborador</label>
          <input
            id="matricula-busca"
            type="text"
            value={matriculaBusca}
            onChange={(e) => setMatriculaBusca(e.target.value)}
            placeholder="Digite a matrícula (ex.: MAT-1001)"
            disabled={buscando}
          />
        </div>
        <button type="submit" className="btn btn-primary" disabled={buscando}>
          {buscando ? 'Consultando...' : 'Consultar'}
        </button>
      </form>

      {colaboradores.length > 0 && (
        <div className="chip-row" aria-label="Atalhos de matrículas cadastradas">
          <span className="chip-label">Matrículas cadastradas:</span>
          {colaboradores.slice(0, 6).map((item) => (
            <button
              key={item.id}
              type="button"
              className="chip"
              onClick={() => executarConsulta(item.matricula)}
              disabled={buscando}
            >
              <strong>{item.matricula}</strong> · {item.nome.split(' ')[0]}
            </button>
          ))}
        </div>
      )}

      {erroBusca && (
        <div className="alert alert-error" role="alert" style={{ marginTop: '1rem', marginBottom: 0 }}>
          {erroBusca}
        </div>
      )}

      {colaborador && (
        <div className="colaborador-summary">
          <div className="colaborador-top">
            <div>
              <h2 className="colaborador-name">{colaborador.nome}</h2>
              <p className="colaborador-role">
                {colaborador.cargo} · Matrícula <strong>{colaborador.matricula}</strong>
              </p>
            </div>

            <div className="badge-group">
              <span
                className={`aso-badge ${isAsoValido ? 'aso-badge-valid' : 'aso-badge-expired'}`}
                aria-label={`Status do ASO: ${colaborador.statusAso}`}
              >
                <span className="status-dot" aria-hidden="true" />
                ASO {colaborador.statusAso}
              </span>
              <span className={`pill ${colaborador.ativo ? 'pill-neutral' : 'pill-warn'}`}>
                {colaborador.ativo ? 'Cadastro Ativo' : 'Cadastro Inativo'}
              </span>
            </div>
          </div>

          <dl className="meta-grid">
            <div className="meta-item">
              <dt>Validade do ASO</dt>
              <dd>{formatDate(colaborador.dataValidadeAso)}</dd>
            </div>
            <div className="meta-item">
              <dt>Data de Referência</dt>
              <dd>{formatDate(colaborador.dataReferencia)}</dd>
            </div>
            <div className="meta-item">
              <dt>Aptidão para EPI</dt>
              <dd className={colaborador.apto ? 'text-success' : 'text-danger'}>
                {colaborador.apto ? 'Apto para recebimento' : 'Bloqueado (inapto)'}
              </dd>
            </div>
          </dl>

          <div className="summary-actions">
            <button
              type="button"
              className="btn btn-primary btn-sm"
              onClick={() => onIrParaEntrega(colaborador.matricula)}
            >
              Ir para Entrega de EPI deste Colaborador
            </button>
          </div>
        </div>
      )}
    </section>
  );
}
