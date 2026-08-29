import { useState } from 'react';
import {
  Alert,
  Box,
  Stack,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { SignalCard } from '../features/chart/SignalCard';
import { useSignals } from '../hooks/queries';
import { TIMEFRAMES } from '../utils/format';

export function SignalsPage() {
  const [timeframe, setTimeframe] = useState('M5');
  const [symbols, setSymbols] = useState('');
  const trimmed = symbols.trim().replace(/\s/g, '');
  const { data, isLoading, isError, error, refetch } = useSignals(timeframe, trimmed || undefined);

  return (
    <>
      <PageHeader
        title="Signals"
        subtitle="Rule-based setups. A score is not a probability of profit."
      />

      <Alert severity="warning" sx={{ mb: 2 }}>
        These are educational, rule-based observations — never guarantees. Always plan your risk
        before acting on any signal.
      </Alert>

      <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} mb={3} alignItems="center">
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
        <TextField
          size="small"
          label="Filter symbols (comma separated)"
          placeholder="AAPL,MSFT"
          value={symbols}
          onChange={(e) => setSymbols(e.target.value.toUpperCase())}
          sx={{ minWidth: 260 }}
        />
      </Stack>

      <QueryState
        isLoading={isLoading}
        isError={isError}
        error={error}
        isEmpty={data?.length === 0}
        emptyMessage="No signals match your filters right now."
        onRetry={refetch}
      >
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', lg: '1fr 1fr' },
            gap: 2,
          }}
        >
          {data?.map((s) => (
            <SignalCard key={`${s.symbol}-${s.generatedAt}`} signal={s} />
          ))}
        </Box>
        <Typography variant="caption" color="text.secondary" mt={2} display="block">
          {data?.length ?? 0} signal(s) shown.
        </Typography>
      </QueryState>
    </>
  );
}
