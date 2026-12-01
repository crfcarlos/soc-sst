import { useMemo, useState } from 'react';
import { sstApi } from '../services/api';
import { formatDate } from '../utils/formatters';
import ColaboradorForm from './ColaboradorForm';

export default function ColaboradoresSection({
  colaboradores,
  loading,
  isAdmin,
  onRefresh,
  onIrParaEntrega
}) {
  const [filtroStatus, setFiltroStatus] = useState('todos'); // todos | ativos | inativos
  const [termoBusca, setTermoBusca] = useState('');
  const [modoFormulario, setModoFormulario] = useState(null); // null | 'create' | 'edit'
  const [colaboradorEdicao, setColaboradorEdicao] = useState(null);
  const [salvando, setSalvando] = useState(false);
  const [erroFormulario, setErroFormulario] = useState(null);
  const [processandoMatricula, setProcessandoMatricula] = useState(null);
  const [feedback, setFeedback] = useState(null);

  const colaboradoresFiltrados = useMemo(() => {
    const termo = termoBusca.trim().toLowerCase();
    return colaboradores.filter((item) => {
      if (filtroStatus === 'ativos' && !item.ativo) return false;
      if (filtroStatus === 'inativos' && item.ativo) return false;
      if (!termo) return true;
      return (
        item.matricula.toLowerCase().includes(termo) ||
        item.nome.toLowerCase().includes(termo) ||
        item.cargo.toLowerCase().includes(termo)
      );
    });
  }, [colaboradores, filtroStatus, termoBusca]);

  function handleAbrirNovo() {
    setErroFormulario(null);
    setFeedback(null);
    setColaboradorEdicao(null);
    setModoFormulario('create');
  }

  function handleAbrirEdicao(item) {
    setErroFormulario(null);
    setFeedback(null);
    setColaboradorEdicao(item);
    setModoFormulario('edit');
  }

  function handleFecharFormulario() {
    setModoFormulario(null);
    setColaboradorEdicao(null);
    setErroFormulario(null);
  }

  async function handleSalvar(dados) {
    setSalvando(true);
    setErroFormulario(null);
    setFeedback(null);

    try {
      if (modoFormulario === 'create') {
        const criado = await sstApi.criarColaborador(dados);
        setFeedback({
          type: 'success',
          title: 'Colaborador cadastrado no MySQL (HTTP 201)',
          message: `${criado.nome} (${criado.matricula}) salvo com sucesso — ASO ${criado.statusAso}.`
        });
      } else {
        const atualizado = await sstApi.atualizarColaborador(colaboradorEdicao.matricula, dados);
        setFeedback({
          type: 'success',
          title: 'Colaborador atualizado no MySQL (HTTP 200)',
          message: `Dados de ${atualizado.nome} (${atualizado.matricula}) atualizados e cache Redis invalidado.`
        });
      }

      handleFecharFormulario();
      await onRefresh();
    } catch (err) {
      setErroFormulario({
        title: `Não foi possível salvar${err.status ? ` (HTTP ${err.status})` : ''}`,
        code: err.code,
        message: err.message
      });
    } finally {
      setSalvando(false);
    }
  }

  async function handleInativar(item) {
    const confirmado = window.confirm(
      `Confirmar inativação lógica de ${item.nome} (${item.matricula})?\n\nO histórico de ASO e EPIs permanecerá preservado no MySQL, mas novas entregas ficarão bloqueadas.`
    );
    if (!confirmado) return;

    setProcessandoMatricula(item.matricula);
    setFeedback(null);

    try {
      const inativado = await sstApi.inativarColaborador(item.matricula);
      setFeedback({
        type: 'success',
        title: 'Colaborador inativado no MySQL (exclusão lógica)',
        message: `${inativado.nome} (${inativado.matricula}) marcado como INATIVO. Histórico SST preservado.`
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
      setProcessandoMatricula(null);
    }
  }

  async function handleReativar(item) {
    setProcessandoMatricula(item.matricula);
    setFeedback(null);

    try {
      const reativado = await sstApi.reativarColaborador(item.matricula);
      setFeedback({
        type: 'success',
        title: 'Colaborador reativado no MySQL (HTTP 200)',
        message: `${reativado.nome} (${reativado.matricula}) voltou a ficar ATIVO e teve o cache Redis atualizado.`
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
      setProcessandoMatricula(null);
    }
  }

  return (
    <section className="card" aria-labelledby="gestao-colab-title">
      <div className="card-header card-header-row">
        <div>
          <h1 id="gestao-colab-title" className="page-title">Gestão de Colaboradores (MySQL)</h1>
          <p className="card-desc">
            Cadastre, consulte, renove o ASO, inative ou reative colaboradores.
            {isAdmin
              ? ' Perfil SST_ADMIN habilitado para inativar e reativar colaboradores.'
              : ' Inativação e reativação restritas ao perfil SST_ADMIN.'}
          </p>
        </div>
        <button
          type="button"
          className="btn btn-primary"
          onClick={handleAbrirNovo}
          disabled={modoFormulario === 'create'}
        >
          + Novo Colaborador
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
        <ColaboradorForm
          key={`${modoFormulario}-${colaboradorEdicao?.matricula || 'new'}`}
          mode={modoFormulario}
          initialData={colaboradorEdicao}
          isAdmin={isAdmin}
          submitting={salvando}
          error={erroFormulario}
          onSubmit={handleSalvar}
          onCancel={handleFecharFormulario}
        />
      )}

      <div className="toolbar-row">
        <div className="field field-grow">
          <label htmlFor="filtro-lista" className="sr-only">Filtrar colaboradores</label>
          <input
            id="filtro-lista"
            type="text"
            value={termoBusca}
            onChange={(e) => setTermoBusca(e.target.value)}
            placeholder="Filtrar por matrícula, nome ou cargo..."
          />
        </div>

        <div className="filter-tabs" role="group" aria-label="Filtrar por situação cadastral">
          <button
            type="button"
            className={`chip ${filtroStatus === 'todos' ? 'chip-active' : ''}`}
            onClick={() => setFiltroStatus('todos')}
          >
            Todos ({colaboradores.length})
          </button>
          <button
            type="button"
            className={`chip ${filtroStatus === 'ativos' ? 'chip-active' : ''}`}
            onClick={() => setFiltroStatus('ativos')}
          >
            Ativos ({colaboradores.filter((c) => c.ativo).length})
          </button>
          <button
            type="button"
            className={`chip ${filtroStatus === 'inativos' ? 'chip-active' : ''}`}
            onClick={() => setFiltroStatus('inativos')}
          >
            Inativos ({colaboradores.filter((c) => !c.ativo).length})
          </button>
        </div>
      </div>

      {loading ? (
        <div className="empty-state">Carregando colaboradores do MySQL...</div>
      ) : colaboradoresFiltrados.length === 0 ? (
        <div className="empty-state">Nenhum colaborador encontrado para o filtro aplicado.</div>
      ) : (
        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Matrícula</th>
                <th>Colaborador / Cargo</th>
                <th>Validade ASO</th>
                <th>Status ASO</th>
                <th>Situação</th>
                <th>Ações</th>
              </tr>
            </thead>
            <tbody>
              {colaboradoresFiltrados.map((item) => (
                <tr key={item.id}>
                  <td className="nowrap">
                    <strong>{item.matricula}</strong>
                  </td>
                  <td>
                    <div className="epi-cell-title">{item.nome}</div>
                    <div className="epi-cell-sub">{item.cargo}</div>
                  </td>
                  <td className="nowrap">{formatDate(item.dataValidadeAso)}</td>
                  <td className="nowrap">
                    <span
                      className={`aso-badge aso-badge-sm ${item.statusAso === 'VALIDO' ? 'aso-badge-valid' : 'aso-badge-expired'}`}
                    >
                      <span className="status-dot" aria-hidden="true" />
                      {item.statusAso}
                    </span>
                  </td>
                  <td className="nowrap">
                    <span className={`pill ${item.ativo ? 'pill-neutral' : 'pill-warn'}`}>
                      {item.ativo ? 'Ativo' : 'Inativo'}
                    </span>
                  </td>
                  <td className="nowrap">
                    <div className="table-actions">
                      <button
                        type="button"
                        className="btn btn-outline btn-xs"
                        onClick={() => onIrParaEntrega(item.matricula)}
                      >
                        Entregar EPI
                      </button>
                      <button
                        type="button"
                        className="btn btn-outline btn-xs"
                        onClick={() => handleAbrirEdicao(item)}
                      >
                        Editar
                      </button>
                      {isAdmin && item.ativo && (
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-xs"
                          onClick={() => handleInativar(item)}
                          disabled={processandoMatricula === item.matricula}
                        >
                          {processandoMatricula === item.matricula ? 'Inativando...' : 'Inativar'}
                        </button>
                      )}
                      {isAdmin && !item.ativo && (
                        <button
                          type="button"
                          className="btn btn-success-outline btn-xs"
                          onClick={() => handleReativar(item)}
                          disabled={processandoMatricula === item.matricula}
                        >
                          {processandoMatricula === item.matricula ? 'Reativando...' : 'Reativar'}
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
