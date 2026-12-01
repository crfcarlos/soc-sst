import { useState } from 'react';

export default function ColaboradorForm({
  mode = 'create',
  initialData = null,
  isAdmin = false,
  submitting = false,
  error = null,
  onSubmit,
  onCancel
}) {
  const isEdit = mode === 'edit';

  const [matricula, setMatricula] = useState(initialData?.matricula || '');
  const [nome, setNome] = useState(initialData?.nome || '');
  const [cargo, setCargo] = useState(initialData?.cargo || '');
  const [dataValidadeAso, setDataValidadeAso] = useState(initialData?.dataValidadeAso || '');
  const [ativo, setAtivo] = useState(initialData?.ativo ?? true);

  function handleSubmit(event) {
    event.preventDefault();
    onSubmit({
      matricula: matricula.trim(),
      nome: nome.trim(),
      cargo: cargo.trim(),
      dataValidadeAso,
      ativo
    });
  }

  return (
    <form onSubmit={handleSubmit} className="crud-form">
      <div className="crud-form-header">
        <div>
          <h3 className="crud-form-title">
            {isEdit ? `Editar Colaborador — ${initialData?.matricula}` : 'Cadastrar Novo Colaborador'}
          </h3>
          <p className="card-desc">
            {isEdit
              ? 'Atualize os dados cadastrais ou renove a data de validade do ASO no MySQL.'
              : 'Os dados serão persistidos diretamente na tabela colaboradores do MySQL.'}
          </p>
        </div>
        <button type="button" className="btn btn-outline btn-sm" onClick={onCancel} disabled={submitting}>
          Cancelar
        </button>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          <strong>{error.title}</strong>
          {error.code && <span className="error-code-tag">{error.code}</span>}
          <p className="alert-text">{error.message}</p>
        </div>
      )}

      <div className="form-grid-2">
        <div className="field">
          <label htmlFor="colab-matricula">Matrícula</label>
          <input
            id="colab-matricula"
            type="text"
            value={matricula}
            onChange={(e) => setMatricula(e.target.value)}
            placeholder="ex.: MAT-2001"
            disabled={submitting || isEdit}
            required
          />
        </div>

        <div className="field">
          <label htmlFor="colab-aso">Data de Validade do ASO</label>
          <input
            id="colab-aso"
            type="date"
            value={dataValidadeAso}
            onChange={(e) => setDataValidadeAso(e.target.value)}
            disabled={submitting}
            required
          />
        </div>

        <div className="field">
          <label htmlFor="colab-nome">Nome Completo</label>
          <input
            id="colab-nome"
            type="text"
            value={nome}
            onChange={(e) => setNome(e.target.value)}
            placeholder="ex.: João Pedro Almeida"
            disabled={submitting}
            required
          />
        </div>

        <div className="field">
          <label htmlFor="colab-cargo">Cargo / Função</label>
          <input
            id="colab-cargo"
            type="text"
            value={cargo}
            onChange={(e) => setCargo(e.target.value)}
            placeholder="ex.: Eletricista NR-10"
            disabled={submitting}
            required
          />
        </div>
      </div>

      <div className="crud-form-footer">
        <label className="checkbox-field">
          <input
            type="checkbox"
            checked={ativo}
            onChange={(e) => setAtivo(e.target.checked)}
            disabled={submitting || (isEdit && !isAdmin)}
          />
          <span>
            Cadastro ativo
            {isEdit && !isAdmin && (
              <small className="muted-inline"> (somente SST_ADMIN altera situação)</small>
            )}
          </span>
        </label>

        <div className="action-group">
          <button type="button" className="btn btn-outline" onClick={onCancel} disabled={submitting}>
            Cancelar
          </button>
          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting
              ? 'Salvando no MySQL...'
              : isEdit
                ? 'Salvar Alterações'
                : 'Cadastrar Colaborador'}
          </button>
        </div>
      </div>
    </form>
  );
}
