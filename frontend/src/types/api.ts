// Typed models mirroring the backend REST API contract.

export type ExecutionMode = 'PAPER';
export type Side = 'LONG' | 'SHORT';
export type OrderSide = 'BUY' | 'SELL';
export type OrderType = 'MARKET' | 'LIMIT' | 'STOP';
export type RiskStatus = 'APPROVED' | 'WARNING' | 'REJECTED';
export type Severity = 'INFO' | 'WARNING' | 'CRITICAL';

// ---- Auth ----
export interface User {
  id: string;
  email: string;
  displayName: string;
  riskAcknowledged: boolean;
  executionMode: ExecutionMode | string;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
}

// ---- Markets ----
export interface IndexQuote {
  symbol: string;
  name: string;
  last: number;
  changePercent: number;
}

export interface Mover {
  symbol: string;
  name: string;
  last: number;
  changePercent: number;
  volume: number;
  relativeVolume: number;
}

export interface MarketOverview {
  sessionStatus: string;
  sessionZone: string;
  dataQuality: string;
  asOf: string;
  indices: IndexQuote[];
  topMovers: Mover[];
  volatilityNote: string;
}

// ---- Instruments ----
export type AssetType = string;

export interface Instrument {
  symbol: string;
  name: string;
  exchange: string;
  currency: string;
  assetType: AssetType;
  tickSize: number;
}

export interface Quote {
  symbol: string;
  timestamp: string;
  bid: number;
  ask: number;
  last: number;
  dayVolume: number;
  previousClose: number;
  changePercent: number;
  quality: string;
}

export interface InstrumentDetail {
  instrument: Instrument;
  quote: Quote;
}

export interface Candle {
  time: number; // epoch seconds
  open: number;
  high: number;
  low: number;
  close: number;
  volume: number;
}

export interface CandleResponse {
  symbol: string;
  timeframe: string;
  dataQuality: string;
  candles: Candle[];
}

export interface Indicators {
  close: number;
  emaFast: number;
  emaSlow: number;
  sma50: number;
  vwap: number;
  rsi: number;
  macd: number;
  macdSignal: number;
  macdHistogram: number;
  atr: number;
  bollingerUpper: number;
  bollingerMiddle: number;
  bollingerLower: number;
  relativeVolume: number;
  volatilityPercent: number;
  previousSessionHigh: number;
  previousSessionLow: number;
  support: number[];
  resistance: number[];
}

export interface IndicatorResponse {
  symbol: string;
  timeframe: string;
  regime: string;
  regimeExplanation: string;
  indicators: Indicators;
}

// ---- Watchlists ----
export interface WatchlistItem {
  symbol: string;
  name: string;
  last: number;
  changePercent: number;
  volume: number;
  relativeVolume: number;
  atr: number;
  trend: string;
  signalStatus: string;
}

export interface Watchlist {
  id: string;
  name: string;
  items: WatchlistItem[];
}

// ---- Strategies ----
export interface StrategySummary {
  id: string;
  name: string;
  description: string;
  suitableRegimes: string[];
  requiredIndicators: string[];
  educationalExample: boolean;
}

export interface ExampleTrade {
  title: string;
  description: string;
  outcomeNote: string;
}

export interface StrategyDetail extends StrategySummary {
  entryConditions: string[];
  exitConditions: string[];
  stopLossMethodology: string;
  takeProfitMethodology: string;
  preferredMarketConditions: string[];
  avoidWhen: string[];
  riskConsiderations: string[];
  learnBeforeUsing: string[];
  exampleTrades: ExampleTrade[];
}

// ---- Signals ----
export interface Signal {
  symbol: string;
  timeframe: string;
  side: Side;
  strategyId: string;
  strategyName: string;
  generatedAt: string;
  entryZoneLow: number;
  entryZoneHigh: number;
  suggestedEntry: number;
  stopLoss: number;
  takeProfit: number;
  riskRewardRatio: number;
  strength: number;
  regime: string;
  supportingConditions: string[];
  contradictingConditions: string[];
  explanation: string;
  dataQuality: string;
  label: string;
  disclaimer: string;
}

// ---- Trade plan / Risk ----
export interface TradePlanRequest {
  accountBalance: number;
  maxRiskPercent: number;
  side: Side;
  entryPrice: number;
  stopLoss: number;
  takeProfit: number;
  feePerTrade: number;
  feePercent: number;
  slippagePercent: number;
  allowFractional: boolean;
  symbol?: string;
}

export interface TradePlan {
  side: Side;
  accountBalance: number;
  riskPercent: number;
  entryPrice: number;
  effectiveEntryPrice: number;
  stopLoss: number;
  takeProfit: number;
  riskAmount: number;
  riskPerUnit: number;
  positionSize: number;
  positionValue: number;
  requiredCapital: number;
  maximumLoss: number;
  potentialProfit: number;
  riskRewardRatio: number;
  estimatedFees: number;
  slippageCost: number;
  sufficientCapital: boolean;
  warnings: string[];
}

export interface RiskFinding {
  code: string;
  severity: Severity | string;
  message: string;
  suggestion: string;
}

export interface RiskDecision {
  status: RiskStatus;
  findings: RiskFinding[];
  plan?: TradePlan;
}

export interface RiskLimits {
  maxRiskPerTradePercent: number;
  maxDailyLossAmount: number;
  maxTradesPerDay: number;
  maxPositionValue: number;
  maxPortfolioExposurePercent: number;
  maxConsecutiveLosses: number;
  minRiskRewardRatio: number;
  maxDrawdownPercent: number;
  sessionStart: string;
  sessionEnd: string;
  tradeCooldownMinutes: number;
}

// ---- Paper trading ----
export interface PaperAccount {
  mode: 'PAPER';
  cash: number;
  equity: number;
  openPnl: number;
  realisedPnlToday: number;
  tradesToday: number;
  consecutiveLosses: number;
  peakEquity: number;
  disciplineScore: number;
}

export type OrderStatus = string;

export interface Order {
  id: string;
  symbol: string;
  side: OrderSide;
  type: OrderType;
  quantity: number;
  limitPrice: number | null;
  stopPrice: number | null;
  stopLoss: number | null;
  takeProfit: number | null;
  status: OrderStatus;
  strategyId: string | null;
  reason: string | null;
  createdAt: string;
  filledPrice: number | null;
  filledAt: string | null;
}

export interface CreateOrderRequest {
  symbol: string;
  side: OrderSide;
  type: OrderType;
  quantity: number;
  limitPrice?: number | null;
  stopPrice?: number | null;
  stopLoss?: number | null;
  takeProfit?: number | null;
  strategyId?: string | null;
  reason: string;
  acknowledgedWarnings: boolean;
}

export interface CreateOrderResponse {
  order: Order;
  riskDecision: RiskDecision;
}

// ---- Positions ----
export interface Position {
  id: string;
  symbol: string;
  side: Side;
  quantity: number;
  entryPrice: number;
  stopLoss: number | null;
  takeProfit: number | null;
  markPrice: number;
  unrealisedPnl: number;
  rMultiple: number;
  openedAt: string;
  strategyId: string | null;
}

// ---- Portfolio ----
export interface EquityPoint {
  timestamp: string;
  equity: number;
}

export interface Portfolio {
  account: PaperAccount;
  positions: Position[];
  exposureValue: number;
  exposurePercent: number;
  equityCurve: EquityPoint[];
}

// ---- Backtests ----
export interface BacktestRequest {
  symbol: string;
  timeframe: string;
  strategyId: string;
  from: string;
  to: string;
  startingCapital: number;
  riskPerTradePercent: number;
  feePerTrade: number;
  feePercent: number;
  slippagePercent: number;
}

export interface BacktestTrade {
  symbol: string;
  side: Side;
  entryTime: string;
  entryPrice: number;
  exitTime: string;
  exitPrice: number;
  quantity: number;
  pnl: number;
  rMultiple: number;
  exitReason: string;
}

export interface BacktestResult {
  startingCapital: number;
  endingCapital: number;
  netPnl: number;
  totalTrades: number;
  winningTrades: number;
  losingTrades: number;
  winRatePercent: number;
  averageWin: number;
  averageLoss: number;
  profitFactor: number;
  expectancy: number;
  averageRMultiple: number;
  largestWin: number;
  largestLoss: number;
  maxConsecutiveWins: number;
  maxConsecutiveLosses: number;
  maxDrawdownAmount: number;
  maxDrawdownPercent: number;
  sharpeRatio: number;
  totalFees: number;
  trades: BacktestTrade[];
  equityCurve: EquityPoint[];
}

export interface BacktestSummary {
  id: string;
  symbol: string;
  strategyId: string;
  createdAt: string;
  netPnl: number;
  totalTrades: number;
  winRatePercent: number;
}

export interface BacktestDetail {
  id: string;
  symbol: string;
  strategyId: string;
  timeframe: string;
  from: string;
  to: string;
  createdAt: string;
  inSample: BacktestResult;
  outOfSample: BacktestResult;
  full: BacktestResult;
  disclaimer: string;
}

// ---- Journal ----
export interface JournalEntry {
  id: string;
  symbol: string;
  side: Side;
  strategyId: string | null;
  setup: string;
  entryReason: string;
  exitReason: string;
  emotionalState: string;
  marketConditions: string;
  mistakes: string;
  whatWentWell: string;
  notes: string;
  screenshotUrl: string | null;
  plannedRisk: number;
  actualRisk: number;
  rMultiple: number;
  pnl: number;
  tradedAt: string;
}

export type JournalEntryInput = Omit<JournalEntry, 'id'>;

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

// ---- Analytics ----
export interface AnalyticsBucket {
  key: string;
  trades: number;
  winRatePercent: number;
  netPnl: number;
  averageRMultiple: number;
}

export interface DisciplineComponent {
  name: string;
  score: number;
  explanation: string;
}

export interface DisciplineScore {
  score: number;
  components: DisciplineComponent[];
  note: string;
}

export interface Analytics {
  byStrategy: AnalyticsBucket[];
  byInstrument: AnalyticsBucket[];
  byHourOfDay: AnalyticsBucket[];
  byDayOfWeek: AnalyticsBucket[];
  byMarketRegime: AnalyticsBucket[];
  bySide: AnalyticsBucket[];
  disciplineScore: DisciplineScore;
}

// ---- Education ----
export interface EducationSummary {
  slug: string;
  title: string;
  category: string;
  summary: string;
  level: string;
}

export interface EducationArticle extends EducationSummary {
  content: string;
}

// ---- Alerts ----
export interface Alert {
  id: string;
  symbol: string;
  type: string;
  level: number;
  note: string;
  triggered: boolean;
  triggeredAt: string | null;
  explanation: string;
  active: boolean;
}

export interface CreateAlertRequest {
  symbol: string;
  type: string;
  level: number;
  note: string;
}

// ---- API error ----
export interface ApiErrorBody {
  message: string;
  details?: string[];
  riskDecision?: RiskDecision;
}
