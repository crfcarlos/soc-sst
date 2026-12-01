import { AuthProvider, useAuth } from './context/AuthContext';
import DashboardPage from './components/DashboardPage';
import LoginPage from './components/LoginPage';

function AppRoutes() {
  const { isAuthenticated } = useAuth();
  return isAuthenticated ? <DashboardPage /> : <LoginPage />;
}

export default function App() {
  return (
    <AuthProvider>
      <AppRoutes />
    </AuthProvider>
  );
}
