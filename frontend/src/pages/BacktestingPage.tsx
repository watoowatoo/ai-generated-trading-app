import { useState } from 'react';
import {
  Alert,
  Button,
  Card,
  CardContent,
  Grid,
  MenuItem,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import { useNavigate } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useBacktests, useCreateBacktest, useStrategies } from '../hooks/queries';
import { getApiErrorMessage } from '../services/apiClient';
import { formatCurrency, formatDate, formatNumber, pnlColor } from '../utils/format';
import { TIMEFRAMES } from '../utils/format';
import type { BacktestRequest } from '../types';

const today = new Date().toISOString().slice(0, 10);
const yearAgo = new Date(Date.now() - 365 * 864e5).toISOString().slice(0, 10);

const defaultForm: BacktestRequest = {
  symbol: 'AAPL',
  timeframe: 'M5',
  strategyId: '',
  from: yearAgo,
  to: today,
  startingCapital: 25000,
  riskPerTradePercent: 1,
  feePerTrade: 1,
  feePercent: 0,
  slippagePercent: 0.05,
};

export function BacktestingPage() {
  const navigate = useNavigate();
  const strategies = useStrategies();
  const list = useBacktests();
  const create = useCreateBacktest();
  const [form, setForm] = useState<BacktestRequest>(defaultForm);

  const run = () => {
    create.mutate(form, { onSuccess: (res) => navigate(`/backtesting/${res.id}`) });
  };

  return (
    <>
      <PageHeader
        title="Backtesting"
        subtitle="Test a strategy on history. Past results never guarantee future results."
      />

      <Alert severity="warning" sx={{ mb: 2 }}>
        Backtests are simplified simulations. They exclude many real-world frictions and cannot
        predict future performance.
      </Alert>

      <Grid container spacing={3}>
        <Grid item xs={12} md={5}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                New backtest
              </Typography>
              <Stack spacing={2}>
                <TextField
                  label="Symbol"
                  size="small"
                  value={form.symbol}
                  onChange={(e) => setForm((f) => ({ ...f, symbol: e.target.value.toUpperCase() }))}
                />
                <TextField
                  select
                  label="Strategy"
                  size="small"
                  value={form.strategyId}
                  onChange={(e) => setForm((f) => ({ ...f, strategyId: e.target.value }))}
                >
                  <MenuItem value="" disabled>
                    Select…
                  </MenuItem>
                  {strategies.data?.map((s) => (
                    <MenuItem key={s.id} value={s.id}>
                      {s.name}
                    </MenuItem>
                  ))}
                </TextField>
                <TextField
                  select
                  label="Timeframe"
                  size="small"
                  value={form.timeframe}
                  onChange={(e) => setForm((f) => ({ ...f, timeframe: e.target.value }))}
                >
                  {TIMEFRAMES.map((tf) => (
                    <MenuItem key={tf} value={tf}>
                      {tf}
                    </MenuItem>
                  ))}
                </TextField>
                <Grid container spacing={2}>
                  <Grid item xs={6}>
                    <TextField
                      label="From"
                      type="date"
                      size="small"
                      fullWidth
                      InputLabelProps={{ shrink: true }}
                      value={form.from}
                      onChange={(e) => setForm((f) => ({ ...f, from: e.target.value }))}
                    />
                  </Grid>
                  <Grid item xs={6}>
                    <TextField
                      label="To"
                      type="date"
                      size="small"
                      fullWidth
                      InputLabelProps={{ shrink: true }}
                      value={form.to}
                      onChange={(e) => setForm((f) => ({ ...f, to: e.target.value }))}
                    />
                  </Grid>
                  <Grid item xs={6}>
                    <TextField
                      label="Starting capital"
                      type="number"
                      size="small"
                      fullWidth
                      value={form.startingCapital}
                      onChange={(e) => setForm((f) => ({ ...f, startingCapital: Number(e.target.value) }))}
                    />
                  </Grid>
                  <Grid item xs={6}>
                    <TextField
                      label="Risk % / trade"
                      type="number"
                      size="small"
                      fullWidth
                      value={form.riskPerTradePercent}
                      onChange={(e) => setForm((f) => ({ ...f, riskPerTradePercent: Number(e.target.value) }))}
                    />
                  </Grid>
                </Grid>
                {create.isError && <Alert severity="error">{getApiErrorMessage(create.error)}</Alert>}
                <Button variant="contained" onClick={run} disabled={!form.strategyId || create.isPending}>
                  {create.isPending ? 'Running…' : 'Run backtest'}
                </Button>
              </Stack>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={7}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Past backtests
              </Typography>
              <QueryState
                isLoading={list.isLoading}
                isError={list.isError}
                error={list.error}
                isEmpty={list.data?.length === 0}
                emptyMessage="No backtests yet."
                onRetry={list.refetch}
              >
                <Table size="small">
                  <TableHead>
                    <TableRow>
                      <TableCell>Symbol</TableCell>
                      <TableCell>Created</TableCell>
                      <TableCell align="right">Net P&L</TableCell>
                      <TableCell align="right">Trades</TableCell>
                      <TableCell align="right">Win %</TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {list.data?.map((b) => (
                      <TableRow
                        key={b.id}
                        hover
                        sx={{ cursor: 'pointer' }}
                        onClick={() => navigate(`/backtesting/${b.id}`)}
                      >
                        <TableCell sx={{ fontWeight: 700 }}>{b.symbol}</TableCell>
                        <TableCell>{formatDate(b.createdAt)}</TableCell>
                        <TableCell align="right" sx={{ color: pnlColor(b.netPnl), fontWeight: 700 }}>
                          {formatCurrency(b.netPnl)}
                        </TableCell>
                        <TableCell align="right">{b.totalTrades}</TableCell>
                        <TableCell align="right">{formatNumber(b.winRatePercent, 1)}%</TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </QueryState>
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </>
  );
}
