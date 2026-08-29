import { Box, Button, Card, CardContent, Chip, Stack, Typography } from '@mui/material';
import SchoolOutlinedIcon from '@mui/icons-material/SchoolOutlined';
import { Link as RouterLink } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useStrategies } from '../hooks/queries';

export function StrategiesPage() {
  const { data, isLoading, isError, error, refetch } = useStrategies();

  return (
    <>
      <PageHeader
        title="Strategies"
        subtitle="Educational playbooks. Study each one before you rely on it."
      />

      <QueryState
        isLoading={isLoading}
        isError={isError}
        error={error}
        isEmpty={data?.length === 0}
        emptyMessage="No strategies available."
        onRetry={refetch}
      >
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', md: '1fr 1fr', lg: '1fr 1fr 1fr' },
            gap: 2,
          }}
        >
          {data?.map((s) => (
            <Card key={s.id}>
              <CardContent>
                <Stack direction="row" justifyContent="space-between" alignItems="flex-start">
                  <Typography variant="h6">{s.name}</Typography>
                  {s.educationalExample && (
                    <Chip size="small" icon={<SchoolOutlinedIcon />} label="Educational" color="info" variant="outlined" />
                  )}
                </Stack>
                <Typography variant="body2" color="text.secondary" my={1}>
                  {s.description}
                </Typography>
                <Stack direction="row" spacing={0.5} flexWrap="wrap" gap={0.5} mb={1}>
                  {s.suitableRegimes.map((r) => (
                    <Chip key={r} size="small" label={r} />
                  ))}
                </Stack>
                <Typography variant="caption" color="text.secondary">
                  Requires: {s.requiredIndicators.join(', ') || '—'}
                </Typography>
                <Box mt={2}>
                  <Button component={RouterLink} to={`/strategies/${s.id}`} variant="outlined" size="small">
                    Learn more
                  </Button>
                </Box>
              </CardContent>
            </Card>
          ))}
        </Box>
      </QueryState>
    </>
  );
}
