import {
  Accordion,
  AccordionDetails,
  AccordionSummary,
  Box,
  Card,
  CardContent,
  Chip,
  Divider,
  Grid,
  Stack,
  Typography,
} from '@mui/material';
import ExpandMoreIcon from '@mui/icons-material/ExpandMore';
import type { IndicatorResponse } from '../../types';
import { formatNumber } from '../../utils/format';

function Metric({ label, value }: { label: string; value: number | undefined }) {
  return (
    <Box display="flex" justifyContent="space-between" py={0.25}>
      <Typography variant="caption" color="text.secondary">
        {label}
      </Typography>
      <Typography variant="caption" fontWeight={700} fontFamily="monospace">
        {formatNumber(value)}
      </Typography>
    </Box>
  );
}

/** Beginner-friendly indicator readout with advanced detail behind an accordion. */
export function IndicatorPanel({ data }: { data: IndicatorResponse }) {
  const ind = data.indicators;
  const rsiColor = ind.rsi >= 70 ? 'error' : ind.rsi <= 30 ? 'success' : 'default';

  return (
    <Card>
      <CardContent>
        <Stack direction="row" justifyContent="space-between" alignItems="center" mb={1}>
          <Typography variant="h6">Indicators</Typography>
          <Chip size="small" label={data.regime} color="info" variant="outlined" />
        </Stack>
        <Typography variant="body2" color="text.secondary" mb={1}>
          {data.regimeExplanation}
        </Typography>
        <Divider sx={{ mb: 1 }} />

        <Grid container columnSpacing={2}>
          <Grid item xs={6}>
            <Metric label="Close" value={ind.close} />
            <Metric label="EMA fast" value={ind.emaFast} />
            <Metric label="EMA slow" value={ind.emaSlow} />
            <Metric label="SMA 50" value={ind.sma50} />
            <Metric label="VWAP" value={ind.vwap} />
            <Box display="flex" justifyContent="space-between" py={0.25}>
              <Typography variant="caption" color="text.secondary">
                RSI
              </Typography>
              <Chip size="small" label={formatNumber(ind.rsi)} color={rsiColor} sx={{ height: 18 }} />
            </Box>
          </Grid>
          <Grid item xs={6}>
            <Metric label="MACD" value={ind.macd} />
            <Metric label="Signal" value={ind.macdSignal} />
            <Metric label="Histogram" value={ind.macdHistogram} />
            <Metric label="ATR" value={ind.atr} />
            <Metric label="Rel. volume" value={ind.relativeVolume} />
            <Metric label="Volatility %" value={ind.volatilityPercent} />
          </Grid>
        </Grid>

        <Accordion disableGutters elevation={0} sx={{ mt: 1, bgcolor: 'transparent' }}>
          <AccordionSummary expandIcon={<ExpandMoreIcon />} sx={{ px: 0 }}>
            <Typography variant="body2">Advanced levels</Typography>
          </AccordionSummary>
          <AccordionDetails sx={{ px: 0 }}>
            <Grid container columnSpacing={2}>
              <Grid item xs={6}>
                <Metric label="Bollinger upper" value={ind.bollingerUpper} />
                <Metric label="Bollinger mid" value={ind.bollingerMiddle} />
                <Metric label="Bollinger lower" value={ind.bollingerLower} />
              </Grid>
              <Grid item xs={6}>
                <Metric label="Prev high" value={ind.previousSessionHigh} />
                <Metric label="Prev low" value={ind.previousSessionLow} />
              </Grid>
            </Grid>
            <Divider sx={{ my: 1 }} />
            <Typography variant="caption" color="text.secondary">
              Support: {ind.support?.map((s) => formatNumber(s)).join(', ') || '—'}
            </Typography>
            <br />
            <Typography variant="caption" color="text.secondary">
              Resistance: {ind.resistance?.map((r) => formatNumber(r)).join(', ') || '—'}
            </Typography>
          </AccordionDetails>
        </Accordion>
      </CardContent>
    </Card>
  );
}
