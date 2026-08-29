import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  alertApi,
  analyticsApi,
  backtestApi,
  educationApi,
  journalApi,
  marketApi,
  paperApi,
  portfolioApi,
  positionApi,
  riskApi,
  signalApi,
  strategyApi,
  tradePlanApi,
  watchlistApi,
} from '../services';
import type {
  BacktestRequest,
  CreateAlertRequest,
  CreateOrderRequest,
  JournalEntryInput,
  RiskLimits,
  TradePlanRequest,
} from '../types';

export const queryKeys = {
  market: ['market'] as const,
  instruments: (query: string) => ['instruments', query] as const,
  instrument: (symbol: string) => ['instrument', symbol] as const,
  candles: (symbol: string, timeframe: string) => ['candles', symbol, timeframe] as const,
  indicators: (symbol: string, timeframe: string) => ['indicators', symbol, timeframe] as const,
  watchlists: ['watchlists'] as const,
  strategies: ['strategies'] as const,
  strategy: (id: string) => ['strategy', id] as const,
  signals: (timeframe: string, symbols?: string) => ['signals', timeframe, symbols] as const,
  riskLimits: ['risk', 'limits'] as const,
  paperAccount: ['paper', 'account'] as const,
  orders: ['paper', 'orders'] as const,
  positions: ['positions'] as const,
  portfolio: ['portfolio'] as const,
  backtests: ['backtests'] as const,
  backtest: (id: string) => ['backtest', id] as const,
  journal: (page: number, size: number) => ['journal', page, size] as const,
  analytics: ['analytics'] as const,
  education: ['education'] as const,
  educationArticle: (slug: string) => ['education', slug] as const,
  alerts: ['alerts'] as const,
};

// ---- Markets ----
export const useMarketOverview = () =>
  useQuery({ queryKey: queryKeys.market, queryFn: marketApi.overview, refetchInterval: 30_000 });

export const useInstrumentSearch = (query: string) =>
  useQuery({
    queryKey: queryKeys.instruments(query),
    queryFn: () => marketApi.searchInstruments(query),
    enabled: query.trim().length > 0,
  });

export const useInstrument = (symbol: string) =>
  useQuery({
    queryKey: queryKeys.instrument(symbol),
    queryFn: () => marketApi.instrument(symbol),
    enabled: Boolean(symbol),
  });

export const useCandles = (symbol: string, timeframe: string) =>
  useQuery({
    queryKey: queryKeys.candles(symbol, timeframe),
    queryFn: () => marketApi.candles(symbol, timeframe),
    enabled: Boolean(symbol),
  });

export const useIndicators = (symbol: string, timeframe: string) =>
  useQuery({
    queryKey: queryKeys.indicators(symbol, timeframe),
    queryFn: () => marketApi.indicators(symbol, timeframe),
    enabled: Boolean(symbol),
  });

// ---- Watchlists ----
export const useWatchlists = () =>
  useQuery({ queryKey: queryKeys.watchlists, queryFn: watchlistApi.list });

export const useWatchlistMutations = () => {
  const qc = useQueryClient();
  const invalidate = () => qc.invalidateQueries({ queryKey: queryKeys.watchlists });
  return {
    create: useMutation({ mutationFn: watchlistApi.create, onSuccess: invalidate }),
    remove: useMutation({ mutationFn: watchlistApi.remove, onSuccess: invalidate }),
    addItem: useMutation({
      mutationFn: (vars: { id: string; symbol: string }) =>
        watchlistApi.addItem(vars.id, vars.symbol),
      onSuccess: invalidate,
    }),
    removeItem: useMutation({
      mutationFn: (vars: { id: string; symbol: string }) =>
        watchlistApi.removeItem(vars.id, vars.symbol),
      onSuccess: invalidate,
    }),
  };
};

// ---- Strategies ----
export const useStrategies = () =>
  useQuery({ queryKey: queryKeys.strategies, queryFn: strategyApi.list });

export const useStrategy = (id: string) =>
  useQuery({
    queryKey: queryKeys.strategy(id),
    queryFn: () => strategyApi.detail(id),
    enabled: Boolean(id),
  });

// ---- Signals ----
export const useSignals = (timeframe: string, symbols?: string) =>
  useQuery({
    queryKey: queryKeys.signals(timeframe, symbols),
    queryFn: () => signalApi.list(timeframe, symbols),
    refetchInterval: 60_000,
  });

// ---- Trade planner ----
export const useCalculateTradePlan = () =>
  useMutation({ mutationFn: (body: TradePlanRequest) => tradePlanApi.calculate(body) });

export const useValidateRisk = () =>
  useMutation({ mutationFn: (body: TradePlanRequest) => riskApi.validate(body) });

// ---- Risk limits ----
export const useRiskLimits = () =>
  useQuery({ queryKey: queryKeys.riskLimits, queryFn: riskApi.limits });

export const useUpdateRiskLimits = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: RiskLimits) => riskApi.updateLimits(body),
    onSuccess: (data) => qc.setQueryData(queryKeys.riskLimits, data),
  });
};

// ---- Paper trading ----
export const usePaperAccount = () =>
  useQuery({ queryKey: queryKeys.paperAccount, queryFn: paperApi.account, refetchInterval: 30_000 });

export const useOrders = () =>
  useQuery({ queryKey: queryKeys.orders, queryFn: paperApi.orders });

export const useCreateOrder = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: CreateOrderRequest) => paperApi.createOrder(body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: queryKeys.orders });
      qc.invalidateQueries({ queryKey: queryKeys.positions });
      qc.invalidateQueries({ queryKey: queryKeys.paperAccount });
      qc.invalidateQueries({ queryKey: queryKeys.portfolio });
    },
  });
};

export const useCancelOrder = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => paperApi.cancelOrder(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: queryKeys.orders }),
  });
};

// ---- Positions ----
export const usePositions = () =>
  useQuery({ queryKey: queryKeys.positions, queryFn: positionApi.list, refetchInterval: 30_000 });

export const useClosePosition = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => positionApi.close(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: queryKeys.positions });
      qc.invalidateQueries({ queryKey: queryKeys.portfolio });
      qc.invalidateQueries({ queryKey: queryKeys.paperAccount });
    },
  });
};

// ---- Portfolio ----
export const usePortfolio = () =>
  useQuery({ queryKey: queryKeys.portfolio, queryFn: portfolioApi.get, refetchInterval: 30_000 });

// ---- Backtests ----
export const useBacktests = () =>
  useQuery({ queryKey: queryKeys.backtests, queryFn: backtestApi.list });

export const useBacktest = (id: string) =>
  useQuery({
    queryKey: queryKeys.backtest(id),
    queryFn: () => backtestApi.detail(id),
    enabled: Boolean(id),
  });

export const useCreateBacktest = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: BacktestRequest) => backtestApi.create(body),
    onSuccess: () => qc.invalidateQueries({ queryKey: queryKeys.backtests }),
  });
};

// ---- Journal ----
export const useJournal = (page: number, size: number) =>
  useQuery({ queryKey: queryKeys.journal(page, size), queryFn: () => journalApi.list(page, size) });

export const useCreateJournalEntry = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: JournalEntryInput) => journalApi.create(body),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['journal'] }),
  });
};

// ---- Analytics ----
export const useAnalytics = () =>
  useQuery({ queryKey: queryKeys.analytics, queryFn: analyticsApi.get });

// ---- Education ----
export const useEducation = () =>
  useQuery({ queryKey: queryKeys.education, queryFn: educationApi.list });

export const useEducationArticle = (slug: string) =>
  useQuery({
    queryKey: queryKeys.educationArticle(slug),
    queryFn: () => educationApi.detail(slug),
    enabled: Boolean(slug),
  });

// ---- Alerts ----
export const useAlerts = () =>
  useQuery({ queryKey: queryKeys.alerts, queryFn: alertApi.list });

export const useAlertMutations = () => {
  const qc = useQueryClient();
  const invalidate = () => qc.invalidateQueries({ queryKey: queryKeys.alerts });
  return {
    create: useMutation({
      mutationFn: (body: CreateAlertRequest) => alertApi.create(body),
      onSuccess: invalidate,
    }),
    remove: useMutation({ mutationFn: (id: string) => alertApi.remove(id), onSuccess: invalidate }),
  };
};