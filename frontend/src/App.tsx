import { Navigate, Route, Routes } from 'react-router-dom';
import { ProtectedRoute } from './components/layout/ProtectedRoute';
import { LoginPage } from './pages/LoginPage';
import { RegisterPage } from './pages/RegisterPage';
import { DashboardPage } from './pages/DashboardPage';
import { MarketsPage } from './pages/MarketsPage';
import { WatchlistPage } from './pages/WatchlistPage';
import { ChartPage } from './pages/ChartPage';
import { StrategiesPage } from './pages/StrategiesPage';
import { StrategyDetailPage } from './pages/StrategyDetailPage';
import { SignalsPage } from './pages/SignalsPage';
import { TradePlannerPage } from './pages/TradePlannerPage';
import { PaperTradingPage } from './pages/PaperTradingPage';
import { PortfolioPage } from './pages/PortfolioPage';
import { PositionsPage } from './pages/PositionsPage';
import { OrdersPage } from './pages/OrdersPage';
import { BacktestingPage } from './pages/BacktestingPage';
import { BacktestDetailPage } from './pages/BacktestDetailPage';
import { JournalPage } from './pages/JournalPage';
import { AnalyticsPage } from './pages/AnalyticsPage';
import { EducationPage } from './pages/EducationPage';
import { EducationArticlePage } from './pages/EducationArticlePage';
import { SettingsPage } from './pages/SettingsPage';
import { RiskManagementPage } from './pages/RiskManagementPage';
import { NotFoundPage } from './pages/NotFoundPage';

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route element={<ProtectedRoute />}>
        <Route path="/dashboard" element={<DashboardPage />} />
        <Route path="/markets" element={<MarketsPage />} />
        <Route path="/watchlist" element={<WatchlistPage />} />
        <Route path="/chart/:symbol" element={<ChartPage />} />
        <Route path="/strategies" element={<StrategiesPage />} />
        <Route path="/strategies/:id" element={<StrategyDetailPage />} />
        <Route path="/signals" element={<SignalsPage />} />
        <Route path="/trade-planner" element={<TradePlannerPage />} />
        <Route path="/paper-trading" element={<PaperTradingPage />} />
        <Route path="/portfolio" element={<PortfolioPage />} />
        <Route path="/positions" element={<PositionsPage />} />
        <Route path="/orders" element={<OrdersPage />} />
        <Route path="/backtesting" element={<BacktestingPage />} />
        <Route path="/backtesting/:id" element={<BacktestDetailPage />} />
        <Route path="/journal" element={<JournalPage />} />
        <Route path="/analytics" element={<AnalyticsPage />} />
        <Route path="/education" element={<EducationPage />} />
        <Route path="/education/:slug" element={<EducationArticlePage />} />
        <Route path="/settings" element={<SettingsPage />} />
        <Route path="/risk-management" element={<RiskManagementPage />} />
      </Route>

      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
