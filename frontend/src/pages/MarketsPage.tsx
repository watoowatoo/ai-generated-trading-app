import {
  Box,
  Card,
  CardContent,
  Chip,
  Grid,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { ChangeChip } from '../components/common/ChangeChip';
import { useMarketOverview } from '../hooks/queries';
import { formatCompact, formatCurrency, formatDateTime, formatNumber } from '../utils/format';

export function MarketsPage() {
  const { data, isLoading, isError, error, refetch } = useMarketOverview();

  return (
    <>
      <PageHeader
        title="Markets"
        subtitle="Session status, indices and today's most active names."
        action={
          data && (
            <Stack direction="row" spacing={1}>
              <Chip label={data.sessionStatus} color="info" variant="outlined" />
              <Chip label={data.dataQuality} color="warning" variant="outlined" />
            </Stack>
          )
        }
      />

      <QueryState isLoading={isLoading} isError={isError} error={error} onRetry={refetch}>
        {data && (
          <>
            <Typography variant="caption" color="text.secondary">
              {data.sessionZone} · as of {formatDateTime(data.asOf)}
            </Typography>

            <Grid container spacing={2} my={1}>
              {data.indices.map((idx) => (
                <Grid item xs={6} md={3} key={idx.symbol}>
                  <Card>
                    <CardContent>
                      <Typography variant="overline" color="text.secondary">
                        {idx.name}
                      </Typography>
                      <Typography variant="h6" fontFamily="monospace">
                        {formatCurrency(idx.last)}
                      </Typography>
                      <ChangeChip value={idx.changePercent} />
                    </CardContent>
                  </Card>
                </Grid>
              ))}
            </Grid>

            <Card>
              <CardContent>
                <Typography variant="h6" gutterBottom>
                  Top movers
                </Typography>
                <Box sx={{ overflowX: 'auto' }}>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell>Symbol</TableCell>
                        <TableCell>Name</TableCell>
                        <TableCell align="right">Last</TableCell>
                        <TableCell align="right">Change</TableCell>
                        <TableCell align="right">Volume</TableCell>
                        <TableCell align="right">Rel. vol</TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {data.topMovers.map((m) => (
                        <TableRow key={m.symbol} hover>
                          <TableCell>
                            <RouterLink to={`/chart/${m.symbol}`} style={{ fontWeight: 700 }}>
                              {m.symbol}
                            </RouterLink>
                          </TableCell>
                          <TableCell>{m.name}</TableCell>
                          <TableCell align="right" sx={{ fontFamily: 'monospace' }}>
                            {formatCurrency(m.last)}
                          </TableCell>
                          <TableCell align="right">
                            <ChangeChip value={m.changePercent} />
                          </TableCell>
                          <TableCell align="right">{formatCompact(m.volume)}</TableCell>
                          <TableCell align="right">{formatNumber(m.relativeVolume, 2)}×</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </Box>
              </CardContent>
            </Card>
          </>
        )}
      </QueryState>
    </>
  );
}
