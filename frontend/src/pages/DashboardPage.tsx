import { Box, Button, Card, CardContent, Chip, Grid, Stack, Typography } from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { StatCard } from '../components/common/StatCard';
import { ChangeChip } from '../components/common/ChangeChip';
import { EquityCurveChart } from '../features/chart/EquityCurveChart';
import { SignalCard } from '../features/chart/SignalCard';
import {
  useMarketOverview,
  usePaperAccount,
  usePortfolio,
  useSignals,
} from '../hooks/queries';
import { useAuth } from '../features/auth/AuthContext';
import { formatCurrency } from '../utils/format';

export function DashboardPage() {
  const { user } = useAuth();
  const account = usePaperAccount();
  const market = useMarketOverview();
  const portfolio = usePortfolio();
  const signals = useSignals('M5');

  return (
    <>
      <PageHeader
        title={`Welcome back, ${user?.displayName ?? 'trader'}`}
        subtitle="Your paper-trading practice cockpit."
        action={
          <Button component={RouterLink} to="/paper-trading" variant="contained">
            New paper trade
          </Button>
        }
      />

      <QueryState isLoading={account.isLoading} isError={account.isError} error={account.error} onRetry={account.refetch}>
        {account.data && (
          <Grid container spacing={2} mb={3}>
            <Grid item xs={6} md={3}>
              <StatCard label="Equity" value={formatCurrency(account.data.equity)} />
            </Grid>
            <Grid item xs={6} md={3}>
              <StatCard label="Cash" value={formatCurrency(account.data.cash)} />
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
                label="Realised today"
                value={formatCurrency(account.data.realisedPnlToday)}
                color={account.data.realisedPnlToday >= 0 ? 'success.main' : 'error.main'}
                helper={`Discipline ${account.data.disciplineScore}`}
              />
            </Grid>
          </Grid>
        )}
      </QueryState>

      <Grid container spacing={3}>
        <Grid item xs={12} md={8}>
          <Card sx={{ mb: 3 }}>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Equity curve
              </Typography>
              <QueryState
                isLoading={portfolio.isLoading}
                isError={portfolio.isError}
                error={portfolio.error}
                isEmpty={portfolio.data?.equityCurve.length === 0}
                emptyMessage="No equity history yet — place a paper trade to get started."
                onRetry={portfolio.refetch}
              >
                {portfolio.data && <EquityCurveChart points={portfolio.data.equityCurve} />}
              </QueryState>
            </CardContent>
          </Card>

          <Typography variant="h6" gutterBottom>
            Latest signals
          </Typography>
          <QueryState
            isLoading={signals.isLoading}
            isError={signals.isError}
            error={signals.error}
            isEmpty={signals.data?.length === 0}
            emptyMessage="No signals right now."
            onRetry={signals.refetch}
          >
            <Stack spacing={2}>
              {signals.data?.slice(0, 2).map((s) => (
                <SignalCard key={`${s.symbol}-${s.generatedAt}`} signal={s} />
              ))}
            </Stack>
          </QueryState>
        </Grid>

        <Grid item xs={12} md={4}>
          <Card>
            <CardContent>
              <Stack direction="row" justifyContent="space-between" alignItems="center" mb={1}>
                <Typography variant="h6">Market snapshot</Typography>
                {market.data && <Chip size="small" variant="outlined" label={market.data.sessionStatus} />}
              </Stack>
              <QueryState
                isLoading={market.isLoading}
                isError={market.isError}
                error={market.error}
                onRetry={market.refetch}
              >
                {market.data && (
                  <Stack spacing={1}>
                    {market.data.indices.map((idx) => (
                      <Box key={idx.symbol} display="flex" justifyContent="space-between">
                        <Typography variant="body2">{idx.name}</Typography>
                        <Stack direction="row" spacing={1} alignItems="center">
                          <Typography variant="body2" fontFamily="monospace">
                            {formatCurrency(idx.last)}
                          </Typography>
                          <ChangeChip value={idx.changePercent} />
                        </Stack>
                      </Box>
                    ))}
                    <Typography variant="caption" color="text.secondary" mt={1}>
                      {market.data.volatilityNote}
                    </Typography>
                    <Button component={RouterLink} to="/markets" size="small" sx={{ alignSelf: 'flex-start' }}>
                      Open markets
                    </Button>
                  </Stack>
                )}
              </QueryState>
            </CardContent>
          </Card>
        </Grid>
      </Grid>
    </>
  );
}
