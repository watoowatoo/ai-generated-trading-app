import {
  Box,
  Card,
  CardContent,
  Chip,
  Grid,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { StatCard } from '../components/common/StatCard';
import { EquityCurveChart } from '../features/chart/EquityCurveChart';
import { usePortfolio } from '../hooks/queries';
import { formatCurrency, formatNumber, formatPercent, pnlColor } from '../utils/format';

export function PortfolioPage() {
  const { data, isLoading, isError, error, refetch } = usePortfolio();

  return (
    <>
      <PageHeader title="Portfolio" subtitle="Account equity, exposure and open risk at a glance." />

      <QueryState isLoading={isLoading} isError={isError} error={error} onRetry={refetch}>
        {data && (
          <>
            <Grid container spacing={2} mb={3}>
              <Grid item xs={6} md={3}>
                <StatCard label="Equity" value={formatCurrency(data.account.equity)} />
              </Grid>
              <Grid item xs={6} md={3}>
                <StatCard label="Cash" value={formatCurrency(data.account.cash)} />
              </Grid>
              <Grid item xs={6} md={3}>
                <StatCard
                  label="Exposure"
                  value={formatCurrency(data.exposureValue)}
                  helper={formatPercent(data.exposurePercent)}
                />
              </Grid>
              <Grid item xs={6} md={3}>
                <StatCard
                  label="Open P&L"
                  value={formatCurrency(data.account.openPnl)}
                  color={pnlColor(data.account.openPnl)}
                />
              </Grid>
            </Grid>

            <Card sx={{ mb: 3 }}>
              <CardContent>
                <Typography variant="h6" gutterBottom>
                  Equity curve
                </Typography>
                <QueryState
                  isLoading={false}
                  isError={false}
                  isEmpty={data.equityCurve.length === 0}
                  emptyMessage="No equity history yet."
                >
                  <EquityCurveChart points={data.equityCurve} />
                </QueryState>
              </CardContent>
            </Card>

            <Card>
              <CardContent>
                <Typography variant="h6" gutterBottom>
                  Holdings
                </Typography>
                {data.positions.length === 0 ? (
                  <Typography color="text.secondary" variant="body2">
                    No open positions.
                  </Typography>
                ) : (
                  <Box sx={{ overflowX: 'auto' }}>
                    <Table size="small">
                      <TableHead>
                        <TableRow>
                          <TableCell>Symbol</TableCell>
                          <TableCell>Side</TableCell>
                          <TableCell align="right">Qty</TableCell>
                          <TableCell align="right">Entry</TableCell>
                          <TableCell align="right">Mark</TableCell>
                          <TableCell align="right">Unrealised</TableCell>
                          <TableCell align="right">R</TableCell>
                        </TableRow>
                      </TableHead>
                      <TableBody>
                        {data.positions.map((p) => (
                          <TableRow key={p.id} hover>
                            <TableCell sx={{ fontWeight: 700 }}>{p.symbol}</TableCell>
                            <TableCell>
                              <Chip size="small" color={p.side === 'LONG' ? 'success' : 'error'} label={p.side} />
                            </TableCell>
                            <TableCell align="right">{formatNumber(p.quantity, 2)}</TableCell>
                            <TableCell align="right" sx={{ fontFamily: 'monospace' }}>
                              {formatCurrency(p.entryPrice)}
                            </TableCell>
                            <TableCell align="right" sx={{ fontFamily: 'monospace' }}>
                              {formatCurrency(p.markPrice)}
                            </TableCell>
                            <TableCell align="right" sx={{ color: pnlColor(p.unrealisedPnl), fontWeight: 700 }}>
                              {formatCurrency(p.unrealisedPnl)}
                            </TableCell>
                            <TableCell align="right" sx={{ color: pnlColor(p.rMultiple) }}>
                              {formatNumber(p.rMultiple, 2)}R
                            </TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </Box>
                )}
              </CardContent>
            </Card>
          </>
        )}
      </QueryState>
    </>
  );
}
