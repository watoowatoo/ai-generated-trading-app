import { useMemo, useState } from 'react';
import {
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Grid,
  Stack,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { CandleChart, type PriceOverlay } from '../features/chart/CandleChart';
import { IndicatorPanel } from '../features/chart/IndicatorPanel';
import { ChangeChip } from '../components/common/ChangeChip';
import { useCandles, useIndicators, useInstrument, useSignals } from '../hooks/queries';
import { TIMEFRAMES, formatCurrency } from '../utils/format';

export function ChartPage() {
  const { symbol = '' } = useParams();
  const [timeframe, setTimeframe] = useState('M5');

  const instrument = useInstrument(symbol);
  const candles = useCandles(symbol, timeframe);
  const indicators = useIndicators(symbol, timeframe);
  const signals = useSignals(timeframe, symbol);

  const symbolSignals = useMemo(
    () => signals.data?.filter((s) => s.symbol === symbol) ?? [],
    [signals.data, symbol],
  );

  const overlays = useMemo<PriceOverlay[]>(() => {
    const first = symbolSignals[0];
    if (!first) return [];
    return [
      { price: first.suggestedEntry, color: '#2f81f7', title: 'Entry' },
      { price: first.stopLoss, color: '#f85149', title: 'Stop' },
      { price: first.takeProfit, color: '#3fb950', title: 'Target' },
    ];
  }, [symbolSignals]);

  return (
    <>
      <PageHeader
        title={`${symbol} chart`}
        subtitle={instrument.data?.instrument.name}
        action={
          <Button component={RouterLink} to="/paper-trading" variant="outlined">
            Trade this
          </Button>
        }
      />

      <Grid container spacing={2} mb={2}>
        <Grid item xs={12} md={8}>
          <Card>
            <CardContent>
              <Stack
                direction="row"
                justifyContent="space-between"
                alignItems="center"
                flexWrap="wrap"
                gap={1}
                mb={1}
              >
                <Stack direction="row" spacing={2} alignItems="baseline">
                  <Typography variant="h5" fontFamily="monospace">
                    {formatCurrency(instrument.data?.quote.last)}
                  </Typography>
                  <ChangeChip value={instrument.data?.quote.changePercent} />
                  {candles.data && (
                    <Chip size="small" variant="outlined" color="info" label={candles.data.dataQuality} />
                  )}
                </Stack>
                <ToggleButtonGroup
                  size="small"
                  exclusive
                  value={timeframe}
                  onChange={(_, v: string | null) => v && setTimeframe(v)}
                >
                  {TIMEFRAMES.map((tf) => (
                    <ToggleButton key={tf} value={tf}>
                      {tf}
                    </ToggleButton>
                  ))}
                </ToggleButtonGroup>
              </Stack>

              <QueryState
                isLoading={candles.isLoading}
                isError={candles.isError}
                error={candles.error}
                isEmpty={candles.data?.candles.length === 0}
                emptyMessage="No candle data for this timeframe."
                onRetry={candles.refetch}
              >
                {candles.data && (
                  <CandleChart candles={candles.data.candles} overlays={overlays} signals={symbolSignals} />
                )}
              </QueryState>

              {overlays.length > 0 && (
                <Stack direction="row" spacing={2} mt={1} flexWrap="wrap">
                  <Chip size="small" sx={{ bgcolor: '#2f81f7' }} label="Entry" />
                  <Chip size="small" sx={{ bgcolor: '#f85149' }} label="Stop" />
                  <Chip size="small" sx={{ bgcolor: '#3fb950' }} label="Target" />
                  <Typography variant="caption" color="text.secondary">
                    Overlays reflect the latest rule-based signal — not a profit guarantee.
                  </Typography>
                </Stack>
              )}
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={4}>
          <Stack spacing={2}>
            <QueryState
              isLoading={indicators.isLoading}
              isError={indicators.isError}
              error={indicators.error}
              onRetry={indicators.refetch}
            >
              {indicators.data && <IndicatorPanel data={indicators.data} />}
            </QueryState>

            {symbolSignals.length > 0 && (
              <Card>
                <CardContent>
                  <Typography variant="h6" gutterBottom>
                    Active signal
                  </Typography>
                  {symbolSignals.slice(0, 1).map((s) => (
                    <Box key={s.generatedAt}>
                      <Chip
                        size="small"
                        color={s.side === 'LONG' ? 'success' : 'error'}
                        label={s.label || `Potential ${s.side} setup`}
                        sx={{ mb: 1, fontWeight: 700 }}
                      />
                      <Typography variant="body2" color="text.secondary">
                        {s.explanation}
                      </Typography>
                    </Box>
                  ))}
                </CardContent>
              </Card>
            )}
          </Stack>
        </Grid>
      </Grid>
    </>
  );
}
