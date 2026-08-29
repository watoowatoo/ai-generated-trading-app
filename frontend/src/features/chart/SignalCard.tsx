import {
  Accordion,
  AccordionDetails,
  AccordionSummary,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  LinearProgress,
  Stack,
  Typography,
} from '@mui/material';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import CheckCircleOutlineIcon from '@mui/icons-material/CheckCircleOutline';
import HighlightOffIcon from '@mui/icons-material/HighlightOff';
import { Link as RouterLink } from 'react-router-dom';
import type { Signal } from '../../types';
import { formatCurrency, formatDateTime, formatNumber } from '../../utils/format';
import { Disclaimer } from '../../components/common/Disclaimer';

/** Card for a single rule-based signal. Strength is clearly not a probability. */
export function SignalCard({ signal }: { signal: Signal }) {
  const long = signal.side === 'LONG';
  const strengthPct = Math.max(0, Math.min(100, signal.strength));

  return (
    <Card>
      <CardContent>
        <Stack direction="row" justifyContent="space-between" alignItems="center" mb={1}>
          <Stack direction="row" spacing={1} alignItems="center">
            <Chip
              color={long ? 'success' : 'error'}
              label={signal.label || `Potential ${signal.side} setup`}
              sx={{ fontWeight: 700 }}
            />
            <Typography variant="h6">{signal.symbol}</Typography>
            <Chip size="small" variant="outlined" label={signal.timeframe} />
          </Stack>
          <Chip size="small" variant="outlined" color="info" label={signal.dataQuality} />
        </Stack>

        <Typography variant="body2" color="text.secondary" mb={1}>
          {signal.strategyName} · {formatDateTime(signal.generatedAt)}
        </Typography>

        <Stack direction="row" spacing={3} flexWrap="wrap" mb={1}>
          <Metric label="Entry" value={formatCurrency(signal.suggestedEntry)} />
          <Metric label="Stop" value={formatCurrency(signal.stopLoss)} color="error.main" />
          <Metric label="Target" value={formatCurrency(signal.takeProfit)} color="success.main" />
          <Metric label="R/R" value={formatNumber(signal.riskRewardRatio, 2)} />
        </Stack>

        <Box mb={1}>
          <Stack direction="row" justifyContent="space-between">
            <Typography variant="caption" color="text.secondary">
              Rule-based strength (NOT a probability of profit)
            </Typography>
            <Typography variant="caption" fontWeight={700}>
              {formatNumber(strengthPct, 0)}/100
            </Typography>
          </Stack>
          <LinearProgress
            variant="determinate"
            value={strengthPct}
            color={strengthPct >= 66 ? 'success' : strengthPct >= 33 ? 'warning' : 'error'}
            sx={{ height: 8, borderRadius: 1 }}
          />
        </Box>

        <Typography variant="body2" mb={1}>
          {signal.explanation}
        </Typography>

        <Accordion disableGutters elevation={0} sx={{ bgcolor: 'transparent' }}>
          <AccordionSummary expandIcon={<ExpandMoreIcon />} sx={{ px: 0 }}>
            <Typography variant="body2">Supporting &amp; contradicting conditions</Typography>
          </AccordionSummary>
          <AccordionDetails sx={{ px: 0 }}>
            <Stack spacing={0.5}>
              {signal.supportingConditions.map((c) => (
                <Stack key={c} direction="row" spacing={1} alignItems="center">
                  <CheckCircleOutlineIcon color="success" fontSize="small" />
                  <Typography variant="body2">{c}</Typography>
                </Stack>
              ))}
              {signal.contradictingConditions.map((c) => (
                <Stack key={c} direction="row" spacing={1} alignItems="center">
                  <HighlightOffIcon color="error" fontSize="small" />
                  <Typography variant="body2">{c}</Typography>
                </Stack>
              ))}
            </Stack>
          </AccordionDetails>
        </Accordion>

        <Divider sx={{ my: 1 }} />
        <Disclaimer text={signal.disclaimer} title="Signal disclaimer" />

        <Stack direction="row" spacing={1} mt={1}>
          <Button component={RouterLink} to={`/chart/${signal.symbol}`} size="small" variant="outlined">
            View chart
          </Button>
          <Button component={RouterLink} to="/trade-planner" size="small">
            Plan trade
          </Button>
        </Stack>
      </CardContent>
    </Card>
  );
}

function Metric({ label, value, color }: { label: string; value: string; color?: string }) {
  return (
    <Box>
      <Typography variant="caption" color="text.secondary" display="block">
        {label}
      </Typography>
      <Typography variant="body1" fontWeight={700} fontFamily="monospace" sx={{ color }}>
        {value}
      </Typography>
    </Box>
  );
}
