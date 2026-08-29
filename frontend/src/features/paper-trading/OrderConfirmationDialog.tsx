import {
  Alert,
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Grid,
  Stack,
  Typography,
} from '@mui/material';
import { RiskWarnings } from '../../components/common/RiskWarnings';
import { formatCurrency, formatNumber } from '../../utils/format';
import type { RiskDecision } from '../../types';

export interface OrderConfirmationDetails {
  symbol: string;
  side: 'BUY' | 'SELL';
  strategyName: string;
  entry: number;
  stopLoss: number;
  takeProfit: number;
  quantity: number;
  positionValue: number;
  riskAmount: number;
  maximumLoss: number;
  riskRewardRatio: number;
  reason: string;
}

interface OrderConfirmationDialogProps {
  open: boolean;
  details: OrderConfirmationDetails;
  riskDecision?: RiskDecision;
  submitting?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

function Line({ label, value, color, strong }: { label: string; value: string; color?: string; strong?: boolean }) {
  return (
    <Box display="flex" justifyContent="space-between" py={0.5}>
      <Typography variant="body2" color="text.secondary">
        {label}
      </Typography>
      <Typography variant="body2" fontWeight={strong ? 800 : 600} sx={{ color: color ?? 'text.primary' }}>
        {value}
      </Typography>
    </Box>
  );
}

/**
 * Mandatory pre-trade confirmation. Shows entry/stop/target, size, risk,
 * MAXIMUM POSSIBLE LOSS, R/R, strategy and the user's written reason, plus
 * any risk-engine findings. Submission is blocked when the decision is
 * REJECTED.
 */
export function OrderConfirmationDialog({
  open,
  details,
  riskDecision,
  submitting,
  onConfirm,
  onCancel,
}: OrderConfirmationDialogProps) {
  const rejected = riskDecision?.status === 'REJECTED';

  return (
    <Dialog open={open} onClose={onCancel} maxWidth="sm" fullWidth>
      <DialogTitle>
        Confirm paper order
        <Chip size="small" color="warning" label="PAPER TRADING" sx={{ ml: 1, fontWeight: 700 }} />
      </DialogTitle>
      <DialogContent dividers>
        <Stack spacing={2}>
          <Stack direction="row" spacing={1} alignItems="center">
            <Chip
              color={details.side === 'BUY' ? 'success' : 'error'}
              label={details.side}
              sx={{ fontWeight: 700 }}
            />
            <Typography variant="h6">{details.symbol || '—'}</Typography>
            <Chip variant="outlined" size="small" label={details.strategyName} />
          </Stack>

          <Box>
            <Grid container columnSpacing={3}>
              <Grid item xs={12} sm={6}>
                <Line label="Entry" value={formatCurrency(details.entry)} />
                <Line label="Stop loss" value={formatCurrency(details.stopLoss)} color="error.main" />
                <Line label="Target" value={formatCurrency(details.takeProfit)} color="success.main" />
                <Line label="Position size" value={`${formatNumber(details.quantity, 4)} units`} />
              </Grid>
              <Grid item xs={12} sm={6}>
                <Line label="Position value" value={formatCurrency(details.positionValue)} />
                <Line label="Risk amount" value={formatCurrency(details.riskAmount)} color="warning.main" />
                <Line
                  label="Maximum possible loss"
                  value={formatCurrency(details.maximumLoss)}
                  color="error.main"
                  strong
                />
                <Line label="Risk / reward" value={formatNumber(details.riskRewardRatio, 2)} />
              </Grid>
            </Grid>
          </Box>

          <Divider />
          <Box>
            <Typography variant="overline" color="text.secondary">
              Why am I taking this trade?
            </Typography>
            <Typography variant="body2" sx={{ fontStyle: 'italic' }}>
              “{details.reason}”
            </Typography>
          </Box>

          {riskDecision && <RiskWarnings decision={riskDecision} />}

          <Alert severity="info">
            Review the maximum possible loss above before confirming. Historical or rule-based
            analysis never guarantees a profitable outcome.
          </Alert>
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onCancel} color="inherit">
          Cancel
        </Button>
        <Button
          variant="contained"
          color={rejected ? 'error' : 'primary'}
          onClick={onConfirm}
          disabled={submitting || rejected}
        >
          {rejected
            ? 'Blocked by risk rules'
            : submitting
              ? 'Submitting…'
              : 'Confirm & place paper order'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
