import { useState } from 'react';

export default function EpiForm({
  mode = 'create',
  initialData = null,
  submitting = false,
  error = null,
  onSubmit,
  onCancel
}) {
  const isEdit = mode === 'edit';

  const [codigo, setCodigo] = useState(initialData?.codigo || '');
  const [descricao, setDescricao] = useState(initialData?.descricao || '');
  const [ca, setCa] = useState(initialData?.ca || '');
  const [ativo, setAtivo] = useState(initialData?.ativo ?? true);

  function handleSubmit(event) {
    event.preventDefault();
    onSubmit({
      codigo: codigo.trim(),
      descricao: descricao.trim(),
      ca: ca.trim(),
      ativo
    });
  }

  return (
    <form onSubmit={handleSubmit} className="crud-form">
      <div className="crud-form-header">
        <div>
          <h3 className="crud-form-title">
            {isEdit ? `Editar EPI — ${initialData?.codigo}` : 'Cadastrar Novo EPI'}
          </h3>
          <p className="card-desc">
            {isEdit
              ? 'Atualize descrição e Certificado de Aprovação (CA). Inativação e reativação são exclusivas de SST_ADMIN.'
              : 'O equipamento será persistido na tabela epis do MySQL e ficará disponível para entregas.'}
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
          <label htmlFor="epi-codigo">Código do EPI</label>
          <input
            id="epi-codigo"
            type="text"
            value={codigo}
            onChange={(e) => setCodigo(e.target.value)}
            placeholder="ex.: EPI-BOT-01"
            disabled={submitting || isEdit}
            required
          />
        </div>

        <div className="field">
          <label htmlFor="epi-ca">Certificado de Aprovação (CA)</label>
          <input
            id="epi-ca"
            type="text"
            value={ca}
            onChange={(e) => setCa(e.target.value)}
            placeholder="ex.: CA-41200"
            disabled={submitting}
            required
          />
        </div>

        <div className="field field-span-2">
          <label htmlFor="epi-descricao">Descrição do Equipamento</label>
          <input
            id="epi-descricao"
            type="text"
            value={descricao}
            onChange={(e) => setDescricao(e.target.value)}
            placeholder="ex.: Botina de Segurança com Biqueira de Composite"
            disabled={submitting}
            required
          />
        </div>
      </div>

      <div className="crud-form-footer">
        {!isEdit ? (
          <label className="checkbox-field">
            <input
              type="checkbox"
              checked={ativo}
              onChange={(e) => setAtivo(e.target.checked)}
              disabled={submitting}
            />
            <span>EPI ativo e disponível para entrega</span>
          </label>
        ) : (
          <span className="muted-inline">
            Situação atual: <strong>{initialData?.ativo ? 'Ativo' : 'Inativo'}</strong> (gerenciada por SST_ADMIN)
          </span>
        )}

        <div className="action-group">
          <button type="button" className="btn btn-outline" onClick={onCancel} disabled={submitting}>
            Cancelar
          </button>
          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting
              ? 'Salvando no MySQL...'
              : isEdit
                ? 'Salvar Alterações'
                : 'Cadastrar EPI'}
          </button>
        </div>
      </div>
    </form>
  );
}
