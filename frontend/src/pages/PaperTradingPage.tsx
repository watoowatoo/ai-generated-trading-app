import { useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  Grid,
  InputAdornment,
  MenuItem,
  Stack,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { StatCard } from '../components/common/StatCard';
import {
  OrderConfirmationDialog,
  type OrderConfirmationDetails,
} from '../features/paper-trading/OrderConfirmationDialog';
import {
  useCreateOrder,
  usePaperAccount,
  useStrategies,
  useValidateRisk,
} from '../hooks/queries';
import { getApiErrorBody, getApiErrorMessage } from '../services/apiClient';
import { formatCurrency, formatNumber } from '../utils/format';
import type {
  CreateOrderRequest,
  OrderSide,
  OrderType,
  RiskDecision,
  Side,
} from '../types';

interface TicketState {
  symbol: string;
  side: OrderSide;
  type: OrderType;
  quantity: number;
  entry: number;
  stopLoss: number;
  takeProfit: number;
  strategyId: string;
  reason: string;
}

const initial: TicketState = {
  symbol: '',
  side: 'BUY',
  type: 'MARKET',
  quantity: 0,
  entry: 0,
  stopLoss: 0,
  takeProfit: 0,
  strategyId: '',
  reason: '',
};

export function PaperTradingPage() {
  const [ticket, setTicket] = useState<TicketState>(initial);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [decision, setDecision] = useState<RiskDecision | undefined>();
  const [submitError, setSubmitError] = useState<string | null>(null);

  const account = usePaperAccount();
  const strategies = useStrategies();
  const validate = useValidateRisk();
  const createOrder = useCreateOrder();

  const strategyName =
    strategies.data?.find((s) => s.id === ticket.strategyId)?.name ?? ticket.strategyId;

  // A trade is only allowed to reach confirmation when every mandatory field is
  // present: strategy, a written reason, and entry/stop/target.
  const readyToReview =
    ticket.symbol.trim() !== '' &&
    ticket.quantity > 0 &&
    ticket.entry > 0 &&
    ticket.stopLoss > 0 &&
    ticket.takeProfit > 0 &&
    ticket.strategyId !== '' &&
    ticket.reason.trim().length >= 10;

  const side: Side = ticket.side === 'BUY' ? 'LONG' : 'SHORT';

  const localMaxLoss = Math.abs(ticket.entry - ticket.stopLoss) * ticket.quantity;
  const localRr =
    ticket.entry !== ticket.stopLoss
      ? Math.abs(ticket.takeProfit - ticket.entry) / Math.abs(ticket.entry - ticket.stopLoss)
      : 0;

  const details: OrderConfirmationDetails = useMemo(() => {
    const plan = decision?.plan;
    return {
      symbol: ticket.symbol,
      side: ticket.side,
      strategyName,
      entry: ticket.entry,
      stopLoss: ticket.stopLoss,
      takeProfit: ticket.takeProfit,
      quantity: plan?.positionSize ?? ticket.quantity,
      positionValue: plan?.positionValue ?? ticket.entry * ticket.quantity,
      riskAmount: plan?.riskAmount ?? localMaxLoss,
      maximumLoss: plan?.maximumLoss ?? localMaxLoss,
      riskRewardRatio: plan?.riskRewardRatio ?? localRr,
      reason: ticket.reason,
    };
  }, [ticket, strategyName, decision, localMaxLoss, localRr]);

  const setNum = (key: keyof TicketState) => (value: string) =>
    setTicket((t) => ({ ...t, [key]: value === '' ? 0 : Number(value) }));

  const handleReview = () => {
    setSubmitError(null);
    setDecision(undefined);
    setDialogOpen(true);
    validate.mutate(
      {
        accountBalance: account.data?.equity ?? 0,
        maxRiskPercent: 1,
        side,
        entryPrice: ticket.entry,
        stopLoss: ticket.stopLoss,
        takeProfit: ticket.takeProfit,
        feePerTrade: 0,
        feePercent: 0,
        slippagePercent: 0,
        allowFractional: true,
        symbol: ticket.symbol,
      },
      { onSuccess: (d) => setDecision(d) },
    );
  };

  const handleConfirm = () => {
    setSubmitError(null);
    const body: CreateOrderRequest = {
      symbol: ticket.symbol,
      side: ticket.side,
      type: ticket.type,
      quantity: ticket.quantity,
      limitPrice: ticket.type === 'LIMIT' ? ticket.entry : null,
      stopPrice: ticket.type === 'STOP' ? ticket.entry : null,
      stopLoss: ticket.stopLoss,
      takeProfit: ticket.takeProfit,
      strategyId: ticket.strategyId,
      reason: ticket.reason,
      acknowledgedWarnings: decision?.status === 'WARNING',
    };
    createOrder.mutate(body, {
      onSuccess: (res) => {
        setDecision(res.riskDecision);
        setDialogOpen(false);
        setTicket(initial);
      },
      onError: (err) => {
        const bodyErr = getApiErrorBody(err);
        if (bodyErr?.riskDecision) setDecision(bodyErr.riskDecision);
        setSubmitError(getApiErrorMessage(err));
      },
    });
  };

  return (
    <>
      <PageHeader
        title="Paper Trading"
        subtitle="Every order is simulated. Practice your process, not your luck."
      />

      <QueryState isLoading={account.isLoading} isError={account.isError} error={account.error} onRetry={account.refetch}>
        {account.data && (
          <Grid container spacing={2} mb={3}>
            <Grid item xs={6} md={3}>
              <StatCard label="Cash" value={formatCurrency(account.data.cash)} />
            </Grid>
            <Grid item xs={6} md={3}>
              <StatCard label="Equity" value={formatCurrency(account.data.equity)} />
            </Grid>
            <Grid item xs={6} md={3}>
              <StatCard
                label="Open P&L"
                value={formatCurrency(account.data.openPnl)}
                color={account.data.openPnl >= 0 ? 'success.main' : 'error.main'}
              />
            </Grid>
            <Grid item xs={6} md={3}>
              <StatCard
                label="Discipline score"
                value={formatNumber(account.data.disciplineScore, 0)}
                helper={`Trades today: ${account.data.tradesToday}`}
              />
            </Grid>
          </Grid>
        )}
      </QueryState>

      <Grid container spacing={3}>
        <Grid item xs={12} md={6}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Order ticket
              </Typography>
              <Stack spacing={2}>
                <ToggleButtonGroup
                  exclusive
                  fullWidth
                  value={ticket.side}
                  onChange={(_, v: OrderSide | null) => v && setTicket((t) => ({ ...t, side: v }))}
                >
                  <ToggleButton value="BUY" color="success">
                    Buy / Long
                  </ToggleButton>
                  <ToggleButton value="SELL" color="error">
                    Sell / Short
                  </ToggleButton>
                </ToggleButtonGroup>

                <Grid container spacing={2}>
                  <Grid item xs={8}>
                    <TextField
                      label="Symbol"
                      required
                      size="small"
                      fullWidth
                      value={ticket.symbol}
                      onChange={(e) => setTicket((t) => ({ ...t, symbol: e.target.value.toUpperCase() }))}
                    />
                  </Grid>
                  <Grid item xs={4}>
                    <TextField
                      select
                      label="Type"
                      size="small"
                      fullWidth
                      value={ticket.type}
                      onChange={(e) => setTicket((t) => ({ ...t, type: e.target.value as OrderType }))}
                    >
                      <MenuItem value="MARKET">Market</MenuItem>
                      <MenuItem value="LIMIT">Limit</MenuItem>
                      <MenuItem value="STOP">Stop</MenuItem>
                    </TextField>
                  </Grid>

                  <Grid item xs={6}>
                    <TextField
                      label="Quantity"
                      type="number"
                      required
                      size="small"
                      fullWidth
                      value={ticket.quantity || ''}
                      onChange={(e) => setNum('quantity')(e.target.value)}
                    />
                  </Grid>
                  <Grid item xs={6}>
                    <TextField
                      label="Entry price"
                      type="number"
                      required
                      size="small"
                      fullWidth
                      value={ticket.entry || ''}
                      onChange={(e) => setNum('entry')(e.target.value)}
                      InputProps={{ startAdornment: <InputAdornment position="start">$</InputAdornment> }}
                    />
                  </Grid>
                  <Grid item xs={6}>
                    <TextField
                      label="Stop loss"
                      type="number"
                      required
                      size="small"
                      fullWidth
                      value={ticket.stopLoss || ''}
                      onChange={(e) => setNum('stopLoss')(e.target.value)}
                      InputProps={{ startAdornment: <InputAdornment position="start">$</InputAdornment> }}
                    />
                  </Grid>
                  <Grid item xs={6}>
                    <TextField
                      label="Take profit"
                      type="number"
                      required
                      size="small"
                      fullWidth
                      value={ticket.takeProfit || ''}
                      onChange={(e) => setNum('takeProfit')(e.target.value)}
                      InputProps={{ startAdornment: <InputAdornment position="start">$</InputAdornment> }}
                    />
                  </Grid>
                </Grid>

                <TextField
                  select
                  label="Strategy (required)"
                  required
                  size="small"
                  value={ticket.strategyId}
                  onChange={(e) => setTicket((t) => ({ ...t, strategyId: e.target.value }))}
                  helperText="Choose the playbook you are following."
                >
                  <MenuItem value="" disabled>
                    Select a strategy…
                  </MenuItem>
                  {strategies.data?.map((s) => (
                    <MenuItem key={s.id} value={s.id}>
                      {s.name}
                    </MenuItem>
                  ))}
                </TextField>

                <TextField
                  label="Why am I taking this trade? (required)"
                  required
                  multiline
                  minRows={2}
                  value={ticket.reason}
                  onChange={(e) => setTicket((t) => ({ ...t, reason: e.target.value }))}
                  helperText={`${ticket.reason.trim().length}/10 characters minimum`}
                  error={ticket.reason.length > 0 && ticket.reason.trim().length < 10}
                />

                <Divider />
                <Box display="flex" justifyContent="space-between">
                  <Typography variant="body2" color="text.secondary">
                    Est. max loss
                  </Typography>
                  <Typography variant="body2" fontWeight={700} color="error.main">
                    {formatCurrency(localMaxLoss)}
                  </Typography>
                </Box>
                <Box display="flex" justifyContent="space-between">
                  <Typography variant="body2" color="text.secondary">
                    Est. risk / reward
                  </Typography>
                  <Typography variant="body2" fontWeight={700}>
                    {formatNumber(localRr, 2)}
                  </Typography>
                </Box>

                {submitError && <Alert severity="error">{submitError}</Alert>}

                <Button
                  variant="contained"
                  size="large"
                  disabled={!readyToReview}
                  onClick={handleReview}
                >
                  Review order
                </Button>
                {!readyToReview && (
                  <Typography variant="caption" color="text.secondary">
                    Strategy, a reason (≥10 chars) and entry/stop/target are required before you can
                    review.
                  </Typography>
                )}
              </Stack>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={6}>
          <Alert severity="info" icon={false}>
            <Typography variant="subtitle2" gutterBottom>
              Pre-trade discipline checklist
            </Typography>
            <Stack spacing={0.5} component="ul" sx={{ pl: 2, m: 0 }}>
              <li>Do I have a defined stop and target?</li>
              <li>Is my risk within my per-trade limit?</li>
              <li>Does this match my chosen strategy's conditions?</li>
              <li>Have I written an honest reason for the trade?</li>
            </Stack>
            <Chip
              size="small"
              color="warning"
              label="MODE: PAPER TRADING"
              sx={{ mt: 2, fontWeight: 700 }}
            />
          </Alert>
        </Grid>
      </Grid>

      <OrderConfirmationDialog
        open={dialogOpen}
        details={details}
        riskDecision={decision}
        submitting={createOrder.isPending || validate.isPending}
        onConfirm={handleConfirm}
        onCancel={() => setDialogOpen(false)}
      />
    </>
  );
}
