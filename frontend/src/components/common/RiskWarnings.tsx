import { Alert, AlertTitle, Box, Chip, Stack, Typography } from '@mui/material';
import type { RiskDecision, RiskFinding, RiskStatus } from '../../types';

function severityFor(status: RiskStatus): 'success' | 'warning' | 'error' {
  switch (status) {
    case 'APPROVED':
      return 'success';
    case 'WARNING':
      return 'warning';
    case 'REJECTED':
    default:
      return 'error';
  }
}

function findingSeverity(severity: string): 'info' | 'warning' | 'error' {
  const value = severity.toUpperCase();
  if (value === 'CRITICAL') return 'error';
  if (value === 'WARNING') return 'warning';
  return 'info';
}

interface RiskWarningsProps {
  decision: RiskDecision | undefined;
  /** Optional extra plain-text warnings (e.g. from a trade plan). */
  warnings?: string[];
}

/**
 * Displays a risk decision status plus every finding with its suggestion.
 * Rejections and warnings are always shown so beginners understand *why* a
 * trade is discouraged.
 */
export function RiskWarnings({ decision, warnings = [] }: RiskWarningsProps) {
  const hasFindings = Boolean(decision?.findings?.length);
  const hasWarnings = warnings.length > 0;
  if (!decision && !hasWarnings) return null;

  return (
    <Stack spacing={1.5}>
      {decision && (
        <Alert severity={severityFor(decision.status)}>
          <AlertTitle>
            Risk check:{' '}
            <Chip
              size="small"
              label={decision.status}
              color={severityFor(decision.status)}
              sx={{ ml: 0.5, fontWeight: 700 }}
            />
          </AlertTitle>
          {decision.status === 'REJECTED'
            ? 'This trade breaches your risk rules and cannot be submitted as-is.'
            : decision.status === 'WARNING'
              ? 'This trade is allowed but carries elevated risk. Review the notes below.'
              : 'This trade is within your configured risk limits.'}
        </Alert>
      )}

      {decision?.findings?.map((finding: RiskFinding, index: number) => (
        <Alert key={`${finding.code}-${index}`} severity={findingSeverity(finding.severity)}>
          <AlertTitle sx={{ mb: 0.5 }}>
            {finding.code}
            <Chip
              size="small"
              variant="outlined"
              label={finding.severity}
              sx={{ ml: 1 }}
              color={findingSeverity(finding.severity)}
            />
          </AlertTitle>
          <Typography variant="body2">{finding.message}</Typography>
          {finding.suggestion && (
            <Box mt={0.5}>
              <Typography variant="caption" color="text.secondary">
                Suggestion:
              </Typography>{' '}
              <Typography variant="caption">{finding.suggestion}</Typography>
            </Box>
          )}
        </Alert>
      ))}

      {warnings.map((warning, index) => (
        <Alert key={`warn-${index}`} severity="warning">
          {warning}
        </Alert>
      ))}
    </Stack>
  );
}
