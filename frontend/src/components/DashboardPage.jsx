import { useCallback, useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { sstApi } from '../services/api';
import ColaboradoresSection from './ColaboradoresSection';
import ConsultaAptidaoSection from './ConsultaAptidaoSection';
import EntregaEpiSection from './EntregaEpiSection';
import EpisSection from './EpisSection';
import Sidebar from './Sidebar';

export default function DashboardPage() {
  const { session, logout } = useAuth();
  const isAdmin = Array.isArray(session?.roles) && session.roles.includes('SST_ADMIN');

  const [activeSection, setActiveSection] = useState('colaboradores');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [matriculaParaEntrega, setMatriculaParaEntrega] = useState('');

  const [colaboradores, setColaboradores] = useState([]);
  const [carregandoColaboradores, setCarregandoColaboradores] = useState(false);

  const [epis, setEpis] = useState([]);
  const [carregandoEpis, setCarregandoEpis] = useState(false);

  const [erroGlobal, setErroGlobal] = useState(null);

  const carregarColaboradores = useCallback(async () => {
    setCarregandoColaboradores(true);
    try {
      const lista = await sstApi.listarColaboradores();
      setColaboradores(Array.isArray(lista) ? lista : []);
    } catch (err) {
      setErroGlobal(`Falha ao carregar colaboradores: ${err.message}`);
    } finally {
      setCarregandoColaboradores(false);
    }
  }, []);

  const carregarEpis = useCallback(async () => {
    setCarregandoEpis(true);
    try {
      const lista = await sstApi.listarEpis();
      setEpis(Array.isArray(lista) ? lista : []);
    } catch (err) {
      setErroGlobal(`Falha ao carregar catálogo de EPIs: ${err.message}`);
    } finally {
      setCarregandoEpis(false);
    }
  }, []);

  useEffect(() => {
    setErroGlobal(null);
    carregarColaboradores();
    carregarEpis();
  }, [carregarColaboradores, carregarEpis]);

  function handleIrParaEntrega(matricula) {
    setMatriculaParaEntrega(matricula);
    setActiveSection('entregas');
  }

  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="app-header-left">
          <button
            type="button"
            className="btn btn-ghost btn-sm mobile-menu-btn"
            onClick={() => setMobileMenuOpen((prev) => !prev)}
            aria-label="Abrir menu lateral"
          >
            ☰
          </button>
          <div className="brand-mark brand-mark-sm" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M12 2L4 5v6c0 5.55 3.84 10.74 8 12 4.16-1.26 8-6.45 8-12V5l-8-3z" />
              <path d="M9 12l2 2 4-4" />
            </svg>
          </div>
          <div className="app-header-brand">
            <span className="app-header-title">SST Operacional</span>
            <span className="app-header-subtitle">Saúde e Segurança do Trabalho</span>
          </div>
        </div>

        <div className="app-header-right">
          <div className="header-user-info">
            <span className="header-user-name">{session?.subject || 'Usuário'}</span>
            <span className="header-user-profile">
              {isAdmin ? 'Perfil SST_ADMIN' : 'Perfil SST_USER'}
              {session?.metodoAutenticacao ? ` · ${session.metodoAutenticacao}` : ''}
            </span>
          </div>
          <button type="button" className="btn btn-ghost" onClick={() => logout()}>
            Sair da conta
          </button>
        </div>
      </header>

      <div className="workspace-layout">
        <Sidebar
          activeSection={activeSection}
          onSelectSection={setActiveSection}
          mobileOpen={mobileMenuOpen}
          onCloseMobile={() => setMobileMenuOpen(false)}
        />

        <div className="workspace-content">
          <main className="workspace-main">
            {erroGlobal && (
              <div className="alert alert-error" role="alert">
                {erroGlobal}
              </div>
            )}

            {activeSection === 'colaboradores' && (
              <ColaboradoresSection
                colaboradores={colaboradores}
                loading={carregandoColaboradores}
                isAdmin={isAdmin}
                onRefresh={carregarColaboradores}
                onIrParaEntrega={handleIrParaEntrega}
              />
            )}

            {activeSection === 'epis' && (
              <EpisSection
                epis={epis}
                loading={carregandoEpis}
                isAdmin={isAdmin}
                onRefresh={carregarEpis}
              />
            )}

            {activeSection === 'consulta' && (
              <ConsultaAptidaoSection
                colaboradores={colaboradores}
                onIrParaEntrega={handleIrParaEntrega}
              />
            )}

            {activeSection === 'entregas' && (
              <EntregaEpiSection
                colaboradores={colaboradores}
                epis={epis}
                initialMatricula={matriculaParaEntrega}
                onRefreshEpis={carregarEpis}
              />
            )}
          </main>
        </div>
      </div>
    </div>
  );
}
