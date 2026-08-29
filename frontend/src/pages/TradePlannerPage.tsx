import { useState } from 'react';
import {
  Alert,
  Button,
  Card,
  CardContent,
  Grid,
  InputAdornment,
  MenuItem,
  Stack,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from '@mui/material';
import { PageHeader } from '../components/common/PageHeader';
import { RiskWarnings } from '../components/common/RiskWarnings';
import { TradePlanResultPanel } from '../features/trade-planner/TradePlanResultPanel';
import { useCalculateTradePlan, useValidateRisk } from '../hooks/queries';
import { getApiErrorMessage } from '../services/apiClient';
import type { Side, TradePlanRequest } from '../types';

const defaultForm: TradePlanRequest = {
  accountBalance: 25000,
  maxRiskPercent: 1,
  side: 'LONG',
  entryPrice: 100,
  stopLoss: 98,
  takeProfit: 106,
  feePerTrade: 1,
  feePercent: 0,
  slippagePercent: 0.05,
  allowFractional: true,
  symbol: '',
};

export function TradePlannerPage() {
  const [form, setForm] = useState<TradePlanRequest>(defaultForm);
  const calc = useCalculateTradePlan();
  const risk = useValidateRisk();

  const setNum = (key: keyof TradePlanRequest) => (value: string) =>
    setForm((f) => ({ ...f, [key]: value === '' ? 0 : Number(value) }));

  const handleCalculate = () => {
    calc.mutate(form);
    risk.mutate(form);
  };

  const numField = (label: string, key: keyof TradePlanRequest, adornment?: string, step = 'any') => (
    <TextField
      label={label}
      type="number"
      value={form[key] as number}
      onChange={(e) => setNum(key)(e.target.value)}
      fullWidth
      size="small"
      inputProps={{ step }}
      InputProps={
        adornment
          ? { endAdornment: <InputAdornment position="end">{adornment}</InputAdornment> }
          : undefined
      }
    />
  );

  return (
    <>
      <PageHeader
        title="Trade Planner"
        subtitle="Size a position from your risk tolerance before you ever place an order."
      />

      <Grid container spacing={3}>
        <Grid item xs={12} md={5}>
          <Card>
            <CardContent>
              <Typography variant="h6" gutterBottom>
                Inputs
              </Typography>
              <Stack spacing={2}>
                <ToggleButtonGroup
                  exclusive
                  fullWidth
                  color="primary"
                  value={form.side}
                  onChange={(_, v: Side | null) => v && setForm((f) => ({ ...f, side: v }))}
                >
                  <ToggleButton value="LONG">Potential LONG</ToggleButton>
                  <ToggleButton value="SHORT">Potential SHORT</ToggleButton>
                </ToggleButtonGroup>

                <TextField
                  label="Symbol (optional)"
                  value={form.symbol ?? ''}
                  onChange={(e) => setForm((f) => ({ ...f, symbol: e.target.value.toUpperCase() }))}
                  fullWidth
                  size="small"
                />

                <Grid container spacing={2}>
                  <Grid item xs={6}>{numField('Account balance', 'accountBalance', '$')}</Grid>
                  <Grid item xs={6}>{numField('Max risk', 'maxRiskPercent', '%')}</Grid>
                  <Grid item xs={6}>{numField('Entry price', 'entryPrice', '$')}</Grid>
                  <Grid item xs={6}>{numField('Stop loss', 'stopLoss', '$')}</Grid>
                  <Grid item xs={6}>{numField('Take profit', 'takeProfit', '$')}</Grid>
                  <Grid item xs={6}>{numField('Fee per trade', 'feePerTrade', '$')}</Grid>
                  <Grid item xs={6}>{numField('Fee percent', 'feePercent', '%')}</Grid>
                  <Grid item xs={6}>{numField('Slippage', 'slippagePercent', '%')}</Grid>
                </Grid>

                <TextField
                  select
                  label="Fractional shares"
                  size="small"
                  value={form.allowFractional ? 'yes' : 'no'}
                  onChange={(e) =>
                    setForm((f) => ({ ...f, allowFractional: e.target.value === 'yes' }))
                  }
                >
                  <MenuItem value="yes">Allowed</MenuItem>
                  <MenuItem value="no">Whole units only</MenuItem>
                </TextField>

                <Button variant="contained" size="large" onClick={handleCalculate} disabled={calc.isPending}>
                  {calc.isPending ? 'Calculating…' : 'Calculate & validate'}
                </Button>
              </Stack>
            </CardContent>
          </Card>
        </Grid>

        <Grid item xs={12} md={7}>
          <Stack spacing={2}>
            {calc.isError && (
              <Alert severity="error">{getApiErrorMessage(calc.error)}</Alert>
            )}
            {calc.data ? (
              <TradePlanResultPanel plan={calc.data} />
            ) : (
              <Alert severity="info">
                Enter your parameters and calculate to see position size, maximum loss and
                risk/reward. This is an educational tool, not financial advice.
              </Alert>
            )}
            {risk.isError && <Alert severity="error">{getApiErrorMessage(risk.error)}</Alert>}
            <RiskWarnings decision={risk.data} warnings={calc.data?.warnings} />
          </Stack>
        </Grid>
      </Grid>
    </>
  );
}
