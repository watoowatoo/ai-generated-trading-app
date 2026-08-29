import {
  Box,
  Card,
  CardContent,
  Chip,
  Divider,
  Grid,
  Stack,
  Typography,
} from '@mui/material';
import type { TradePlan } from '../../types';
import { formatCurrency, formatNumber } from '../../utils/format';

interface TradePlanResultPanelProps {
  plan: TradePlan;
}

interface Row {
  label: string;
  value: string;
  emphasize?: boolean;
  color?: string;
}

/**
 * Read-only summary of a calculated trade plan. Always surfaces the maximum
 * possible loss and risk/reward so beginners see downside before upside.
 */
export function TradePlanResultPanel({ plan }: TradePlanResultPanelProps) {
  const rows: Row[] = [
    { label: 'Direction', value: plan.side },
    { label: 'Effective entry', value: formatCurrency(plan.effectiveEntryPrice) },
    { label: 'Stop loss', value: formatCurrency(plan.stopLoss) },
    { label: 'Target', value: formatCurrency(plan.takeProfit) },
    { label: 'Risk per unit', value: formatCurrency(plan.riskPerUnit) },
    { label: 'Position size', value: `${formatNumber(plan.positionSize, 4)} units` },
    { label: 'Position value', value: formatCurrency(plan.positionValue) },
    { label: 'Required capital', value: formatCurrency(plan.requiredCapital) },
    {
      label: 'Risk amount',
      value: formatCurrency(plan.riskAmount),
      color: 'warning.main',
    },
    {
      label: 'Maximum possible loss',
      value: formatCurrency(plan.maximumLoss),
      emphasize: true,
      color: 'error.main',
    },
    {
      label: 'Potential profit',
      value: formatCurrency(plan.potentialProfit),
      color: 'success.main',
    },
    { label: 'Estimated fees', value: formatCurrency(plan.estimatedFees) },
    { label: 'Slippage cost', value: formatCurrency(plan.slippageCost) },
  ];

  return (
    <Card>
      <CardContent>
        <Stack direction="row" justifyContent="space-between" alignItems="center" mb={1}>
          <Typography variant="h6">Trade plan</Typography>
          <Chip
            label={`R/R ${formatNumber(plan.riskRewardRatio, 2)}`}
            color={plan.riskRewardRatio >= 2 ? 'success' : plan.riskRewardRatio >= 1 ? 'warning' : 'error'}
            sx={{ fontWeight: 700 }}
          />
        </Stack>

        {!plan.sufficientCapital && (
          <Chip
            color="error"
            size="small"
            label="Insufficient capital for this position"
            sx={{ mb: 1 }}
          />
        )}

        <Divider sx={{ mb: 1 }} />
        <Grid container spacing={1}>
          {rows.map((row) => (
            <Grid key={row.label} item xs={12} sm={6}>
              <Box
                display="flex"
                justifyContent="space-between"
                alignItems="baseline"
                py={0.5}
                px={row.emphasize ? 1 : 0}
                sx={
                  row.emphasize
                    ? { bgcolor: 'rgba(248,81,73,0.08)', borderRadius: 1 }
                    : undefined
                }
              >
                <Typography variant="body2" color="text.secondary">
                  {row.label}
                </Typography>
                <Typography
                  variant="body2"
                  fontWeight={row.emphasize ? 800 : 600}
                  sx={{ color: row.color ?? 'text.primary' }}
                >
                  {row.value}
                </Typography>
              </Box>
            </Grid>
          ))}
        </Grid>

        <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 2 }}>
          Position sizing is based on your stated account balance and risk percentage. It does not
          guarantee any outcome — losses can exceed estimates during fast markets or gaps.
        </Typography>
      </CardContent>
    </Card>
  );
}
