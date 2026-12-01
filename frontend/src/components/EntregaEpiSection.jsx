import { useCallback, useEffect, useState } from 'react';
import { sstApi } from '../services/api';
import { formatDate, formatDateTime, resolveEpiLabel } from '../utils/formatters';

export default function EntregaEpiSection({
  colaboradores,
  epis,
  initialMatricula,
  onRefreshEpis
}) {
  const [matriculaSelecionada, setMatriculaSelecionada] = useState(
    initialMatricula || colaboradores[0]?.matricula || ''
  );
  const [colaborador, setColaborador] = useState(null);
  const [entregas, setEntregas] = useState([]);
  const [carregandoColaborador, setCarregandoColaborador] = useState(false);
  const [erroColaborador, setErroColaborador] = useState(null);

  const [epiSelecionado, setEpiSelecionado] = useState('');
  const [registrando, setRegistrando] = useState(false);
  const [feedbackEntrega, setFeedbackEntrega] = useState(null);

  useEffect(() => {
    if (initialMatricula) {
      setMatriculaSelecionada(initialMatricula);
    } else if (!matriculaSelecionada && colaboradores.length > 0) {
      setMatriculaSelecionada(colaboradores[0].matricula);
    }
  }, [initialMatricula, colaboradores, matriculaSelecionada]);

  useEffect(() => {
    if (!epiSelecionado && epis.length > 0) {
      const primeiroAtivo = epis.find((e) => e.ativo) || epis[0];
      setEpiSelecionado(primeiroAtivo.id);
    }
  }, [epis, epiSelecionado]);

  const carregarContexto = useCallback(async (matricula) => {
    const clean = (matricula || '').trim();
    if (!clean) {
      setColaborador(null);
      setEntregas([]);
      return;
    }

    setCarregandoColaborador(true);
    setErroColaborador(null);
    setFeedbackEntrega(null);

    try {
      const dados = await sstApi.consultarColaborador(clean);
      setColaborador(dados);

      const historico = await sstApi.listarEntregasEpi(dados.matricula);
      setEntregas(Array.isArray(historico) ? historico : []);
    } catch (err) {
      setColaborador(null);
      setEntregas([]);
      setErroColaborador(err.status ? `[HTTP ${err.status}] ${err.message}` : err.message);
    } finally {
      setCarregandoColaborador(false);
    }
  }, []);

  useEffect(() => {
    if (matriculaSelecionada) {
      carregarContexto(matriculaSelecionada);
    }
  }, [matriculaSelecionada, carregarContexto]);

  async function handleRegistrarEntrega(event) {
    event.preventDefault();
    if (!colaborador) return;

    if (!epiSelecionado) {
      setFeedbackEntrega({
        type: 'error',
        title: 'EPI obrigatório',
        message: 'Cadastre ou selecione um EPI da lista do MySQL antes de registrar.'
      });
      return;
    }

    setRegistrando(true);
    setFeedbackEntrega(null);

    try {
      const entregaCriada = await sstApi.registrarEntregaEpi(colaborador.matricula, epiSelecionado);
      setFeedbackEntrega({
        type: 'success',
        title: 'Entrega de EPI registrada com sucesso (HTTP 201)',
        message: `EPI ${entregaCriada.codigoEpi || entregaCriada.epiId} (${entregaCriada.caEpi || 'CA'}) vinculado à matrícula ${entregaCriada.matriculaColaborador} em ${formatDateTime(entregaCriada.dataEntrega)}.`
      });

      const historicoAtualizado = await sstApi.listarEntregasEpi(colaborador.matricula);
      setEntregas(Array.isArray(historicoAtualizado) ? historicoAtualizado : []);
    } catch (err) {
      const isAsoVencido = err.status === 422 && err.code === 'ASO_VENCIDO';
      setFeedbackEntrega({
        type: 'error',
        title: isAsoVencido
          ? 'Entrega bloqueada — ASO vencido (HTTP 422)'
          : `Não foi possível registrar a entrega${err.status ? ` (HTTP ${err.status})` : ''}`,
        code: err.code,
        message: err.message
      });
    } finally {
      setRegistrando(false);
    }
  }

  return (
    <div className="section-stack">
      <section className="card" aria-labelledby="seletor-colab-title">
        <div className="card-header card-header-row">
          <div>
            <h1 id="seletor-colab-title" className="page-title">Registrar Entrega de EPI</h1>
            <p className="card-desc">
              Selecione o colaborador e o EPI carregados diretamente do MySQL. A API valida ASO, situação cadastral e disponibilidade do EPI.
            </p>
          </div>
          <button type="button" className="btn btn-outline btn-sm" onClick={onRefreshEpis}>
            Atualizar Catálogo EPI
          </button>
        </div>

        <div className="field">
          <label htmlFor="entrega-colab-select">Colaborador destinatário</label>
          <select
            id="entrega-colab-select"
            value={matriculaSelecionada}
            onChange={(e) => setMatriculaSelecionada(e.target.value)}
            disabled={carregandoColaborador || colaboradores.length === 0}
          >
            {colaboradores.length === 0 && <option value="">Nenhum colaborador cadastrado no MySQL</option>}
            {colaboradores.map((item) => (
              <option key={item.id} value={item.matricula}>
                {item.matricula} — {item.nome} ({item.cargo}) · ASO {item.statusAso}{!item.ativo ? ' [INATIVO]' : ''}
              </option>
            ))}
          </select>
        </div>

        {erroColaborador && (
          <div className="alert alert-error" role="alert" style={{ marginTop: '1rem', marginBottom: 0 }}>
            {erroColaborador}
          </div>
        )}

        {colaborador && (
          <div className="colaborador-summary">
            <div className="colaborador-top">
              <div>
                <h2 className="colaborador-name">{colaborador.nome}</h2>
                <p className="colaborador-role">
                  {colaborador.cargo} · Matrícula <strong>{colaborador.matricula}</strong> · ASO válido até{' '}
                  <strong>{formatDate(colaborador.dataValidadeAso)}</strong>
                </p>
              </div>
              <div className="badge-group">
                <span
                  className={`aso-badge ${colaborador.statusAso === 'VALIDO' ? 'aso-badge-valid' : 'aso-badge-expired'}`}
                >
                  <span className="status-dot" aria-hidden="true" />
                  ASO {colaborador.statusAso}
                </span>
                <span className={`pill ${colaborador.ativo ? 'pill-neutral' : 'pill-warn'}`}>
                  {colaborador.ativo ? 'Ativo' : 'Inativo'}
                </span>
              </div>
            </div>
          </div>
        )}
      </section>

      {colaborador && (
        <div className="dashboard-grid">
          <section className="card" aria-labelledby="form-entrega-title">
            <div className="card-header">
              <div>
                <h2 id="form-entrega-title" className="card-title">Nova Entrega</h2>
                <p className="card-desc">
                  Lista de EPIs sincronizada com a tabela <code>epis</code> do MySQL ({epis.length} registro(s)).
                </p>
              </div>
            </div>

            {!colaborador.apto && (
              <div className="alert alert-warning" role="status">
                Colaborador atualmente <strong>inapto</strong> ({!colaborador.ativo ? 'inativo' : 'ASO vencido'}).
                O envio permanecerá liberado para validar o bloqueio <strong>HTTP 422</strong> da API.
              </div>
            )}

            {feedbackEntrega && (
              <div
                className={`alert ${feedbackEntrega.type === 'success' ? 'alert-success' : 'alert-error'}`}
                role="alert"
              >
                <strong>{feedbackEntrega.title}</strong>
                {feedbackEntrega.code && <span className="error-code-tag">{feedbackEntrega.code}</span>}
                <p className="alert-text">{feedbackEntrega.message}</p>
              </div>
            )}

            <form onSubmit={handleRegistrarEntrega} className="form-stack">
              <div className="field">
                <label htmlFor="epi-select">Equipamento de Proteção Individual (EPI)</label>
                <select
                  id="epi-select"
                  value={epiSelecionado}
                  onChange={(e) => setEpiSelecionado(e.target.value)}
                  disabled={registrando || epis.length === 0}
                  required
                >
                  {epis.length === 0 && <option value="">Nenhum EPI cadastrado no MySQL</option>}
                  {epis.map((epi) => (
                    <option key={epi.id} value={epi.id}>
                      {epi.codigo} — {epi.descricao} ({epi.ca}){!epi.ativo ? ' [INATIVO]' : ''}
                    </option>
                  ))}
                </select>
              </div>

              <button
                type="submit"
                className="btn btn-primary"
                disabled={registrando || epis.length === 0}
              >
                {registrando ? 'Registrando entrega...' : 'Registrar Entrega de EPI'}
              </button>
            </form>
          </section>

          <section className="card" aria-labelledby="historico-title">
            <div className="card-header">
              <div>
                <h2 id="historico-title" className="card-title">Histórico de Entregas</h2>
                <p className="card-desc">
                  Registros recentes para <strong>{colaborador.matricula}</strong> ({entregas.length})
                </p>
              </div>
            </div>

            {entregas.length === 0 ? (
              <div className="empty-state">
                Nenhuma entrega de EPI registrada para esta matrícula até o momento.
              </div>
            ) : (
              <div className="table-wrapper">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Data / Hora</th>
                      <th>EPI</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {entregas.map((entrega) => (
                      <tr key={entrega.id}>
                        <td className="nowrap">{formatDateTime(entrega.dataEntrega)}</td>
                        <td>
                          <div className="epi-cell-title">{resolveEpiLabel(entrega.epiId, epis)}</div>
                          <div className="epi-cell-sub">ID: {entrega.id}</div>
                        </td>
                        <td>
                          <span className="pill pill-success">{entrega.status}</span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
