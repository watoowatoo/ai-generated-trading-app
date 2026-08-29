import {
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
} from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useClosePosition, usePositions } from '../hooks/queries';
import { formatCurrency, formatDateTime, formatNumber, pnlColor } from '../utils/format';

export function PositionsPage() {
  const { data, isLoading, isError, error, refetch } = usePositions();
  const close = useClosePosition();

  return (
    <>
      <PageHeader title="Open positions" subtitle="Simulated positions currently held." />

      <QueryState
        isLoading={isLoading}
        isError={isError}
        error={error}
        isEmpty={data?.length === 0}
        emptyMessage="No open positions."
        onRetry={refetch}
      >
        <Card>
          <CardContent>
            <Box sx={{ overflowX: 'auto' }}>
              <Table size="small">
                <TableHead>
                  <TableRow>
                    <TableCell>Symbol</TableCell>
                    <TableCell>Side</TableCell>
                    <TableCell align="right">Qty</TableCell>
                    <TableCell align="right">Entry</TableCell>
                    <TableCell align="right">Mark</TableCell>
                    <TableCell align="right">Stop</TableCell>
                    <TableCell align="right">Target</TableCell>
                    <TableCell align="right">Unrealised</TableCell>
                    <TableCell align="right">R</TableCell>
                    <TableCell>Opened</TableCell>
                    <TableCell />
                  </TableRow>
                </TableHead>
                <TableBody>
                  {data?.map((p) => (
                    <TableRow key={p.id} hover>
                      <TableCell>
                        <RouterLink to={`/chart/${p.symbol}`} style={{ fontWeight: 700 }}>
                          {p.symbol}
                        </RouterLink>
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          color={p.side === 'LONG' ? 'success' : 'error'}
                          label={p.side}
                        />
                      </TableCell>
                      <TableCell align="right">{formatNumber(p.quantity, 2)}</TableCell>
                      <TableCell align="right" sx={{ fontFamily: 'monospace' }}>
                        {formatCurrency(p.entryPrice)}
                      </TableCell>
                      <TableCell align="right" sx={{ fontFamily: 'monospace' }}>
                        {formatCurrency(p.markPrice)}
                      </TableCell>
                      <TableCell align="right">{formatCurrency(p.stopLoss)}</TableCell>
                      <TableCell align="right">{formatCurrency(p.takeProfit)}</TableCell>
                      <TableCell align="right" sx={{ color: pnlColor(p.unrealisedPnl), fontWeight: 700 }}>
                        {formatCurrency(p.unrealisedPnl)}
                      </TableCell>
                      <TableCell align="right" sx={{ color: pnlColor(p.rMultiple) }}>
                        {formatNumber(p.rMultiple, 2)}R
                      </TableCell>
                      <TableCell>{formatDateTime(p.openedAt)}</TableCell>
                      <TableCell align="right">
                        <Button
                          size="small"
                          color="error"
                          variant="outlined"
                          onClick={() => close.mutate(p.id)}
                          disabled={close.isPending}
                        >
                          Close
                        </Button>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Box>
          </CardContent>
        </Card>
      </QueryState>
    </>
  );
}
