const MENU_ITEMS = [
  {
    id: 'colaboradores',
    label: 'Gestão de Colaboradores',
    description: 'CRUD no MySQL e ASO',
    icon: (
      <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2">
        <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2" />
        <circle cx="9" cy="7" r="4" />
        <path d="M23 21v-2a4 4 0 0 0-3-3.87" />
        <path d="M16 3.13a4 4 0 0 1 0 7.75" />
      </svg>
    )
  },
  {
    id: 'epis',
    label: 'Catálogo de EPIs',
    description: 'Cadastro e CA no MySQL',
    icon: (
      <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2">
        <path d="M12 2L4 5v6c0 5.55 3.84 10.74 8 12 4.16-1.26 8-6.45 8-12V5l-8-3z" />
        <path d="M9 12l2 2 4-4" />
      </svg>
    )
  },
  {
    id: 'consulta',
    label: 'Consulta por Matrícula',
    description: 'Aptidão e status do ASO',
    icon: (
      <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2">
        <circle cx="11" cy="11" r="8" />
        <path d="M21 21l-4.35-4.35" />
      </svg>
    )
  },
  {
    id: 'entregas',
    label: 'Registrar Entrega de EPI',
    description: 'Vínculo e histórico NR-6',
    icon: (
      <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2">
        <path d="M9 11l3 3L22 4" />
        <path d="M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11" />
      </svg>
    )
  }
];

export default function Sidebar({
  activeSection,
  onSelectSection,
  mobileOpen,
  onCloseMobile
}) {
  function handleNavigate(sectionId) {
    onSelectSection(sectionId);
    onCloseMobile();
  }

  return (
    <>
      {mobileOpen && (
        <div
          className="sidebar-backdrop"
          onClick={onCloseMobile}
          aria-hidden="true"
        />
      )}

      <aside
        className={`sidebar ${mobileOpen ? 'sidebar-open' : ''}`}
        aria-label="Menu principal SST"
      >
        <nav className="sidebar-nav">
          <span className="sidebar-group-label">Módulos</span>
          {MENU_ITEMS.map((item) => {
            const isActive = activeSection === item.id;
            return (
              <button
                key={item.id}
                type="button"
                className={`sidebar-item ${isActive ? 'sidebar-item-active' : ''}`}
                onClick={() => handleNavigate(item.id)}
                aria-current={isActive ? 'page' : undefined}
              >
                <span className="sidebar-item-icon" aria-hidden="true">{item.icon}</span>
                <span className="sidebar-item-text">
                  <span className="sidebar-item-title">{item.label}</span>
                  <span className="sidebar-item-desc">{item.description}</span>
                </span>
              </button>
            );
          })}
        </nav>
      </aside>
    </>
  );
}
