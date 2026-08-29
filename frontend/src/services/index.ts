import { apiClient } from './apiClient';
import type {
  Alert,
  Analytics,
  AuthResponse,
  BacktestDetail,
  BacktestRequest,
  BacktestSummary,
  CandleResponse,
  CreateAlertRequest,
  CreateOrderRequest,
  CreateOrderResponse,
  EducationArticle,
  EducationSummary,
  IndicatorResponse,
  Instrument,
  InstrumentDetail,
  JournalEntry,
  JournalEntryInput,
  LoginRequest,
  MarketOverview,
  Order,
  Page,
  PaperAccount,
  Portfolio,
  Position,
  RegisterRequest,
  RiskDecision,
  RiskLimits,
  Signal,
  StrategyDetail,
  StrategySummary,
  TradePlan,
  TradePlanRequest,
  User,
  Watchlist,
} from '../types';

// ---- Auth ----
export const authApi = {
  register: (body: RegisterRequest) =>
    apiClient.post<AuthResponse>('/auth/register', body).then((r) => r.data),
  login: (body: LoginRequest) =>
    apiClient.post<AuthResponse>('/auth/login', body).then((r) => r.data),
  me: () => apiClient.get<User>('/auth/me').then((r) => r.data),
  acknowledgeRisk: () =>
    apiClient.post<User>('/auth/acknowledge-risk').then((r) => r.data),
};

// ---- Markets & instruments ----
export const marketApi = {
  overview: () => apiClient.get<MarketOverview>('/markets').then((r) => r.data),
  searchInstruments: (query: string) =>
    apiClient
      .get<Instrument[]>('/instruments', { params: { query } })
      .then((r) => r.data),
  instrument: (symbol: string) =>
    apiClient.get<InstrumentDetail>(`/instruments/${symbol}`).then((r) => r.data),
  candles: (symbol: string, timeframe: string, limit = 500) =>
    apiClient
      .get<CandleResponse>(`/instruments/${symbol}/candles`, {
        params: { timeframe, limit },
      })
      .then((r) => r.data),
  indicators: (symbol: string, timeframe: string) =>
    apiClient
      .get<IndicatorResponse>(`/instruments/${symbol}/indicators`, {
        params: { timeframe },
      })
      .then((r) => r.data),
};

// ---- Watchlists ----
export const watchlistApi = {
  list: () => apiClient.get<Watchlist[]>('/watchlists').then((r) => r.data),
  create: (name: string) =>
    apiClient.post<Watchlist>('/watchlists', { name }).then((r) => r.data),
  remove: (id: string) => apiClient.delete(`/watchlists/${id}`).then(() => undefined),
  addItem: (id: string, symbol: string) =>
    apiClient
      .post<Watchlist>(`/watchlists/${id}/items`, { symbol })
      .then((r) => r.data),
  removeItem: (id: string, symbol: string) =>
    apiClient.delete(`/watchlists/${id}/items/${symbol}`).then(() => undefined),
};

// ---- Strategies ----
export const strategyApi = {
  list: () => apiClient.get<StrategySummary[]>('/strategies').then((r) => r.data),
  detail: (id: string) =>
    apiClient.get<StrategyDetail>(`/strategies/${id}`).then((r) => r.data),
};

// ---- Signals ----
export const signalApi = {
  list: (timeframe: string, symbols?: string) =>
    apiClient
      .get<Signal[]>('/signals', { params: { timeframe, symbols } })
      .then((r) => r.data),
};

// ---- Trade plans & risk ----
export const tradePlanApi = {
  calculate: (body: TradePlanRequest) =>
    apiClient.post<TradePlan>('/trade-plans/calculate', body).then((r) => r.data),
};

export const riskApi = {
  validate: (body: TradePlanRequest) =>
    apiClient.post<RiskDecision>('/risk/validate', body).then((r) => r.data),
  limits: () => apiClient.get<RiskLimits>('/risk/limits').then((r) => r.data),
  updateLimits: (body: RiskLimits) =>
    apiClient.put<RiskLimits>('/risk/limits', body).then((r) => r.data),
};

// ---- Paper trading ----
export const paperApi = {
  account: () => apiClient.get<PaperAccount>('/paper/account').then((r) => r.data),
  orders: () => apiClient.get<Order[]>('/paper/orders').then((r) => r.data),
  createOrder: (body: CreateOrderRequest) =>
    apiClient.post<CreateOrderResponse>('/paper/orders', body).then((r) => r.data),
  cancelOrder: (id: string) =>
    apiClient.delete(`/paper/orders/${id}`).then(() => undefined),
};

// ---- Positions ----
export const positionApi = {
  list: () => apiClient.get<Position[]>('/positions').then((r) => r.data),
  close: (id: string) =>
    apiClient.post(`/positions/${id}/close`).then((r) => r.data),
};

// ---- Portfolio ----
export const portfolioApi = {
  get: () => apiClient.get<Portfolio>('/portfolio').then((r) => r.data),
};

// ---- Backtests ----
export const backtestApi = {
  list: () => apiClient.get<BacktestSummary[]>('/backtests').then((r) => r.data),
  create: (body: BacktestRequest) =>
    apiClient.post<BacktestDetail>('/backtests', body).then((r) => r.data),
  detail: (id: string) =>
    apiClient.get<BacktestDetail>(`/backtests/${id}`).then((r) => r.data),
};

// ---- Journal ----
export const journalApi = {
  list: (page = 0, size = 20) =>
    apiClient
      .get<Page<JournalEntry>>('/journal', { params: { page, size } })
      .then((r) => r.data),
  create: (body: JournalEntryInput) =>
    apiClient.post<JournalEntry>('/journal', body).then((r) => r.data),
};

// ---- Analytics ----
export const analyticsApi = {
  get: () => apiClient.get<Analytics>('/analytics').then((r) => r.data),
};

// ---- Education ----
export const educationApi = {
  list: () => apiClient.get<EducationSummary[]>('/education').then((r) => r.data),
  detail: (slug: string) =>
    apiClient.get<EducationArticle>(`/education/${slug}`).then((r) => r.data),
};

// ---- Alerts ----
export const alertApi = {
  list: () => apiClient.get<Alert[]>('/alerts').then((r) => r.data),
  create: (body: CreateAlertRequest) =>
    apiClient.post<Alert>('/alerts', body).then((r) => r.data),
  remove: (id: string) => apiClient.delete(`/alerts/${id}`).then(() => undefined),
};
