import {
  Box,
  Card,
  CardContent,
  Grid,
  LinearProgress,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useAnalytics } from '../hooks/queries';
import { formatCurrency, formatNumber, pnlColor } from '../utils/format';
import type { AnalyticsBucket } from '../types';

function BucketTable({ title, buckets }: { title: string; buckets: AnalyticsBucket[] }) {
  return (
    <Card>
      <CardContent>
        <Typography variant="h6" gutterBottom>
          {title}
        </Typography>
        {buckets.length === 0 ? (
          <Typography variant="body2" color="text.secondary">
            No data yet.
          </Typography>
        ) : (
          <Table size="small">
            <TableHead>
              <TableRow>
                <TableCell>{title}</TableCell>
                <TableCell align="right">Trades</TableCell>
                <TableCell align="right">Win %</TableCell>
                <TableCell align="right">Net P&L</TableCell>
                <TableCell align="right">Avg R</TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {buckets.map((b) => (
                <TableRow key={b.key} hover>
                  <TableCell>{b.key}</TableCell>
                  <TableCell align="right">{b.trades}</TableCell>
                  <TableCell align="right">{formatNumber(b.winRatePercent, 1)}%</TableCell>
                  <TableCell align="right" sx={{ color: pnlColor(b.netPnl), fontWeight: 700 }}>
                    {formatCurrency(b.netPnl)}
                  </TableCell>
                  <TableCell align="right" sx={{ color: pnlColor(b.averageRMultiple) }}>
                    {formatNumber(b.averageRMultiple, 2)}R
                  </TableCell>
                </TableRow>
              ))}
            </TableBody>
          </Table>
        )}
      </CardContent>
    </Card>
  );
}

export function AnalyticsPage() {
  const { data, isLoading, isError, error, refetch } = useAnalytics();

  return (
    <>
      <PageHeader
        title="Analytics"
        subtitle="Understand where your edge — and your leaks — really are."
      />

      <QueryState isLoading={isLoading} isError={isError} error={error} onRetry={refetch}>
        {data && (
          <>
            <Card sx={{ mb: 3 }}>
              <CardContent>
                <Typography variant="h6" gutterBottom>
                  Discipline score
                </Typography>
                <Stack direction="row" spacing={2} alignItems="center" mb={2}>
                  <Typography variant="h3">{formatNumber(data.disciplineScore.score, 0)}</Typography>
                  <Box flex={1}>
                    <LinearProgress
                      variant="determinate"
                      value={Math.min(100, data.disciplineScore.score)}
                      sx={{ height: 10, borderRadius: 1 }}
                    />
                    <Typography variant="caption" color="text.secondary">
                      {data.disciplineScore.note}
                    </Typography>
                  </Box>
                </Stack>
                <Grid container spacing={2}>
                  {data.disciplineScore.components.map((c) => (
                    <Grid item xs={12} sm={6} md={4} key={c.name}>
                      <Box>
                        <Stack direction="row" justifyContent="space-between">
                          <Typography variant="body2">{c.name}</Typography>
                          <Typography variant="body2" fontWeight={700}>
                            {formatNumber(c.score, 0)}
                          </Typography>
                        </Stack>
                        <Typography variant="caption" color="text.secondary">
                          {c.explanation}
                        </Typography>
                      </Box>
                    </Grid>
                  ))}
                </Grid>
              </CardContent>
            </Card>

            <Grid container spacing={2}>
              <Grid item xs={12} md={6}><BucketTable title="By strategy" buckets={data.byStrategy} /></Grid>
              <Grid item xs={12} md={6}><BucketTable title="By instrument" buckets={data.byInstrument} /></Grid>
              <Grid item xs={12} md={6}><BucketTable title="By hour of day" buckets={data.byHourOfDay} /></Grid>
              <Grid item xs={12} md={6}><BucketTable title="By day of week" buckets={data.byDayOfWeek} /></Grid>
              <Grid item xs={12} md={6}><BucketTable title="By market regime" buckets={data.byMarketRegime} /></Grid>
              <Grid item xs={12} md={6}><BucketTable title="By side" buckets={data.bySide} /></Grid>
            </Grid>
          </>
        )}
      </QueryState>
    </>
  );
}
