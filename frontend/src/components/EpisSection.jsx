import { useMemo, useState } from 'react';
import { sstApi } from '../services/api';
import EpiForm from './EpiForm';

export default function EpisSection({ epis, loading, isAdmin, onRefresh }) {
  const [filtroStatus, setFiltroStatus] = useState('todos'); // todos | ativos | inativos
  const [termoBusca, setTermoBusca] = useState('');
  const [modoFormulario, setModoFormulario] = useState(null); // null | 'create' | 'edit'
  const [epiEdicao, setEpiEdicao] = useState(null);
  const [salvando, setSalvando] = useState(false);
  const [erroFormulario, setErroFormulario] = useState(null);
  const [processandoId, setProcessandoId] = useState(null);
  const [feedback, setFeedback] = useState(null);

  const episFiltrados = useMemo(() => {
    const termo = termoBusca.trim().toLowerCase();
    return epis.filter((item) => {
      if (filtroStatus === 'ativos' && !item.ativo) return false;
      if (filtroStatus === 'inativos' && item.ativo) return false;
      if (!termo) return true;
      return (
        item.codigo.toLowerCase().includes(termo) ||
        item.descricao.toLowerCase().includes(termo) ||
        item.ca.toLowerCase().includes(termo)
      );
    });
  }, [epis, filtroStatus, termoBusca]);

  function handleAbrirNovo() {
    setErroFormulario(null);
    setFeedback(null);
    setEpiEdicao(null);
    setModoFormulario('create');
  }

  function handleAbrirEdicao(epi) {
    setErroFormulario(null);
    setFeedback(null);
    setEpiEdicao(epi);
    setModoFormulario('edit');
  }

  function handleFecharFormulario() {
    setModoFormulario(null);
    setEpiEdicao(null);
    setErroFormulario(null);
  }

  async function handleSalvar(dados) {
    setSalvando(true);
    setErroFormulario(null);
    setFeedback(null);

    try {
      if (modoFormulario === 'create') {
        const criado = await sstApi.criarEpi(dados);
        setFeedback({
          type: 'success',
          title: 'EPI cadastrado no MySQL (HTTP 201)',
          message: `${criado.codigo} — ${criado.descricao} (${criado.ca}) salvo com sucesso.`
        });
      } else {
        const atualizado = await sstApi.atualizarEpi(epiEdicao.id, dados);
        setFeedback({
          type: 'success',
          title: 'EPI atualizado no MySQL (HTTP 200)',
          message: `${atualizado.codigo} — ${atualizado.descricao} (${atualizado.ca}) atualizado.`
        });
      }

      handleFecharFormulario();
      await onRefresh();
    } catch (err) {
      setErroFormulario({
        title: `Não foi possível salvar o EPI${err.status ? ` (HTTP ${err.status})` : ''}`,
        code: err.code,
        message: err.message
      });
    } finally {
      setSalvando(false);
    }
  }

  async function handleInativar(epi) {
    const confirmado = window.confirm(
      `Confirmar inativação lógica do EPI ${epi.codigo} (${epi.descricao})?\n\nO registro permanece no MySQL para histórico NR-6, mas novas entregas deste EPI serão bloqueadas.`
    );
    if (!confirmado) return;

    setProcessandoId(epi.id);
    setFeedback(null);

    try {
      const inativado = await sstApi.inativarEpi(epi.id);
      setFeedback({
        type: 'success',
        title: 'EPI inativado no MySQL (exclusão lógica)',
        message: `${inativado.codigo} marcado como INATIVO. Histórico NR-6 preservado.`
      });
      await onRefresh();
    } catch (err) {
      setFeedback({
        type: 'error',
        title: `Não foi possível inativar${err.status ? ` (HTTP ${err.status})` : ''}`,
        code: err.code,
        message: err.message
      });
    } finally {
      setProcessandoId(null);
    }
  }

  async function handleReativar(epi) {
    setProcessandoId(epi.id);
    setFeedback(null);

    try {
      const reativado = await sstApi.reativarEpi(epi.id);
      setFeedback({
        type: 'success',
        title: 'EPI reativado no MySQL (HTTP 200)',
        message: `${reativado.codigo} voltou a ficar ATIVO e disponível para entrega.`
      });
      await onRefresh();
    } catch (err) {
      setFeedback({
        type: 'error',
        title: `Não foi possível reativar${err.status ? ` (HTTP ${err.status})` : ''}`,
        code: err.code,
        message: err.message
      });
    } finally {
      setProcessandoId(null);
    }
  }

  return (
    <section className="card" aria-labelledby="gestao-epi-title">
      <div className="card-header card-header-row">
        <div>
          <h1 id="gestao-epi-title" className="page-title">Catálogo de EPIs (MySQL)</h1>
          <p className="card-desc">
            Gerencie Equipamentos de Proteção Individual e Certificados de Aprovação (CA) direto do banco de dados.
            {isAdmin
              ? ' Perfil SST_ADMIN habilitado para inativar e reativar EPIs.'
              : ' Inativação e reativação restritas ao perfil SST_ADMIN.'}
          </p>
        </div>
        <button
          type="button"
          className="btn btn-primary"
          onClick={handleAbrirNovo}
          disabled={modoFormulario === 'create'}
        >
          + Novo EPI
        </button>
      </div>

      {feedback && (
        <div
          className={`alert ${feedback.type === 'success' ? 'alert-success' : 'alert-error'}`}
          role="alert"
        >
          <strong>{feedback.title}</strong>
          {feedback.code && <span className="error-code-tag">{feedback.code}</span>}
          <p className="alert-text">{feedback.message}</p>
        </div>
      )}

      {modoFormulario && (
        <EpiForm
          key={`${modoFormulario}-${epiEdicao?.id || 'new'}`}
          mode={modoFormulario}
          initialData={epiEdicao}
          submitting={salvando}
          error={erroFormulario}
          onSubmit={handleSalvar}
          onCancel={handleFecharFormulario}
        />
      )}

      <div className="toolbar-row">
        <div className="field field-grow">
          <label htmlFor="filtro-epis" className="sr-only">Filtrar EPIs</label>
          <input
            id="filtro-epis"
            type="text"
            value={termoBusca}
            onChange={(e) => setTermoBusca(e.target.value)}
            placeholder="Filtrar por código, descrição ou CA..."
          />
        </div>

        <div className="filter-tabs" role="group" aria-label="Filtrar EPIs por situação">
          <button
            type="button"
            className={`chip ${filtroStatus === 'todos' ? 'chip-active' : ''}`}
            onClick={() => setFiltroStatus('todos')}
          >
            Todos ({epis.length})
          </button>
          <button
            type="button"
            className={`chip ${filtroStatus === 'ativos' ? 'chip-active' : ''}`}
            onClick={() => setFiltroStatus('ativos')}
          >
            Ativos ({epis.filter((e) => e.ativo).length})
          </button>
          <button
            type="button"
            className={`chip ${filtroStatus === 'inativos' ? 'chip-active' : ''}`}
            onClick={() => setFiltroStatus('inativos')}
          >
            Inativos ({epis.filter((e) => !e.ativo).length})
          </button>
        </div>
      </div>

      {loading ? (
        <div className="empty-state">Carregando catálogo de EPIs do MySQL...</div>
      ) : episFiltrados.length === 0 ? (
        <div className="empty-state">Nenhum EPI encontrado para o filtro aplicado.</div>
      ) : (
        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Código</th>
                <th>Descrição</th>
                <th>CA</th>
                <th>Situação</th>
                <th>Ações</th>
              </tr>
            </thead>
            <tbody>
              {episFiltrados.map((epi) => (
                <tr key={epi.id}>
                  <td className="nowrap">
                    <strong>{epi.codigo}</strong>
                  </td>
                  <td>
                    <div className="epi-cell-title">{epi.descricao}</div>
                    <div className="epi-cell-sub">ID: {epi.id}</div>
                  </td>
                  <td className="nowrap">
                    <code>{epi.ca}</code>
                  </td>
                  <td className="nowrap">
                    <span className={`pill ${epi.ativo ? 'pill-success' : 'pill-warn'}`}>
                      {epi.ativo ? 'Ativo' : 'Inativo'}
                    </span>
                  </td>
                  <td className="nowrap">
                    <div className="table-actions">
                      <button
                        type="button"
                        className="btn btn-outline btn-xs"
                        onClick={() => handleAbrirEdicao(epi)}
                      >
                        Editar
                      </button>
                      {isAdmin && epi.ativo && (
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-xs"
                          onClick={() => handleInativar(epi)}
                          disabled={processandoId === epi.id}
                        >
                          {processandoId === epi.id ? 'Inativando...' : 'Inativar'}
                        </button>
                      )}
                      {isAdmin && !epi.ativo && (
                        <button
                          type="button"
                          className="btn btn-success-outline btn-xs"
                          onClick={() => handleReativar(epi)}
                          disabled={processandoId === epi.id}
                        >
                          {processandoId === epi.id ? 'Reativando...' : 'Reativar'}
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
