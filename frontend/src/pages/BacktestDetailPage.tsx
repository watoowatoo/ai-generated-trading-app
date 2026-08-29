import { useState } from 'react';
import {
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Grid,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Tab,
  Tabs,
  Typography,
} from '@mui/material';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { Disclaimer } from '../components/common/Disclaimer';
import { StatCard } from '../components/common/StatCard';
import { EquityCurveChart } from '../features/chart/EquityCurveChart';
import { useBacktest } from '../hooks/queries';
import { formatCurrency, formatDateTime, formatNumber, pnlColor } from '../utils/format';
import type { BacktestResult } from '../types';

function ResultView({ result }: { result: BacktestResult }) {
  const stats: { label: string; value: string; color?: string }[] = [
    { label: 'Net P&L', value: formatCurrency(result.netPnl), color: pnlColor(result.netPnl) },
    { label: 'Ending capital', value: formatCurrency(result.endingCapital) },
    { label: 'Win rate', value: `${formatNumber(result.winRatePercent, 1)}%` },
    { label: 'Profit factor', value: formatNumber(result.profitFactor, 2) },
    { label: 'Expectancy', value: formatCurrency(result.expectancy) },
    { label: 'Avg R', value: `${formatNumber(result.averageRMultiple, 2)}R` },
    { label: 'Max drawdown', value: `${formatNumber(result.maxDrawdownPercent, 1)}%`, color: 'error.main' },
    { label: 'Sharpe', value: formatNumber(result.sharpeRatio, 2) },
  ];

  return (
    <Box>
      <Grid container spacing={2} mb={2}>
        {stats.map((s) => (
          <Grid item xs={6} sm={3} key={s.label}>
            <StatCard label={s.label} value={s.value} color={s.color} />
          </Grid>
        ))}
      </Grid>

      <Grid container spacing={2} mb={2}>
        <Grid item xs={6} sm={3}>
          <Typography variant="caption" color="text.secondary">Total trades</Typography>
          <Typography>{result.totalTrades}</Typography>
        </Grid>
        <Grid item xs={6} sm={3}>
          <Typography variant="caption" color="text.secondary">Win / Loss</Typography>
          <Typography>{result.winningTrades} / {result.losingTrades}</Typography>
        </Grid>
        <Grid item xs={6} sm={3}>
          <Typography variant="caption" color="text.secondary">Avg win / loss</Typography>
          <Typography>{formatCurrency(result.averageWin)} / {formatCurrency(result.averageLoss)}</Typography>
        </Grid>
        <Grid item xs={6} sm={3}>
          <Typography variant="caption" color="text.secondary">Total fees</Typography>
          <Typography>{formatCurrency(result.totalFees)}</Typography>
        </Grid>
      </Grid>

      {result.equityCurve.length > 0 && (
        <Card sx={{ mb: 2 }}>
          <CardContent>
            <Typography variant="subtitle1" gutterBottom>Equity curve</Typography>
            <EquityCurveChart points={result.equityCurve} height={220} />
          </CardContent>
        </Card>
      )}

      <Card>
        <CardContent>
          <Typography variant="subtitle1" gutterBottom>Trades</Typography>
          <Box sx={{ overflowX: 'auto' }}>
            <Table size="small">
              <TableHead>
                <TableRow>
                  <TableCell>Side</TableCell>
                  <TableCell>Entry</TableCell>
                  <TableCell>Exit</TableCell>
                  <TableCell align="right">Qty</TableCell>
                  <TableCell align="right">P&L</TableCell>
                  <TableCell align="right">R</TableCell>
                  <TableCell>Reason</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {result.trades.map((t, i) => (
                  <TableRow key={`${t.entryTime}-${i}`} hover>
                    <TableCell>
                      <Chip size="small" color={t.side === 'LONG' ? 'success' : 'error'} label={t.side} />
                    </TableCell>
                    <TableCell>
                      {formatDateTime(t.entryTime)} @ {formatCurrency(t.entryPrice)}
                    </TableCell>
                    <TableCell>
                      {formatDateTime(t.exitTime)} @ {formatCurrency(t.exitPrice)}
                    </TableCell>
                    <TableCell align="right">{formatNumber(t.quantity, 2)}</TableCell>
                    <TableCell align="right" sx={{ color: pnlColor(t.pnl), fontWeight: 700 }}>
                      {formatCurrency(t.pnl)}
                    </TableCell>
                    <TableCell align="right" sx={{ color: pnlColor(t.rMultiple) }}>
                      {formatNumber(t.rMultiple, 2)}R
                    </TableCell>
                    <TableCell>{t.exitReason}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </Box>
        </CardContent>
      </Card>
    </Box>
  );
}

export function BacktestDetailPage() {
  const { id = '' } = useParams();
  const { data, isLoading, isError, error, refetch } = useBacktest(id);
  const [tab, setTab] = useState(0);

  const results = data ? [data.full, data.inSample, data.outOfSample] : [];

  return (
    <>
      <PageHeader
        title={data ? `Backtest · ${data.symbol}` : 'Backtest'}
        subtitle={data ? `${data.timeframe} · ${data.from} → ${data.to}` : undefined}
        action={
          <Button component={RouterLink} to="/backtesting" variant="outlined">
            Back
          </Button>
        }
      />

      <QueryState isLoading={isLoading} isError={isError} error={error} onRetry={refetch}>
        {data && (
          <>
            <Disclaimer text={data.disclaimer} title="Backtest disclaimer" />
            <Tabs value={tab} onChange={(_, v) => setTab(v)} sx={{ mb: 2 }}>
              <Tab label="Full period" />
              <Tab label="In-sample" />
              <Tab label="Out-of-sample" />
            </Tabs>
            <ResultView result={results[tab]} />
          </>
        )}
      </QueryState>
    </>
  );
}
