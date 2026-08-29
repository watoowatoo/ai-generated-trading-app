import type { ReactNode } from 'react';
import { Alert, Box, Button, CircularProgress, Typography } from '@mui/material';
import { getApiErrorMessage } from '../../services/apiClient';

interface QueryStateProps {
  isLoading: boolean;
  isError: boolean;
  error?: unknown;
  isEmpty?: boolean;
  emptyMessage?: string;
  onRetry?: () => void;
  children: ReactNode;
  loadingLabel?: string;
}

/** Standardised loading / error / empty handling for query-driven views. */
export function QueryState({
  isLoading,
  isError,
  error,
  isEmpty,
  emptyMessage = 'Nothing to show yet.',
  onRetry,
  children,
  loadingLabel,
}: QueryStateProps) {
  if (isLoading) {
    return (
      <Box display="flex" flexDirection="column" alignItems="center" gap={2} py={6}>
        <CircularProgress />
        {loadingLabel && (
          <Typography color="text.secondary" variant="body2">
            {loadingLabel}
          </Typography>
        )}
      </Box>
    );
  }

  if (isError) {
    return (
      <Alert
        severity="error"
        action={
          onRetry ? (
            <Button color="inherit" size="small" onClick={onRetry}>
              Retry
            </Button>
          ) : undefined
        }
      >
        {getApiErrorMessage(error)}
      </Alert>
    );
  }

  if (isEmpty) {
    return (
      <Box py={6} textAlign="center">
        <Typography color="text.secondary">{emptyMessage}</Typography>
      </Box>
    );
  }

  return <>{children}</>;
}
