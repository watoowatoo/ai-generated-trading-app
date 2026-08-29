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
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useCancelOrder, useOrders } from '../hooks/queries';
import { formatCurrency, formatDateTime, formatNumber } from '../utils/format';

function statusColor(status: string): 'default' | 'success' | 'warning' | 'error' | 'info' {
  const s = status.toUpperCase();
  if (s.includes('FILL')) return 'success';
  if (s.includes('CANCEL') || s.includes('REJECT')) return 'error';
  if (s.includes('PENDING') || s.includes('OPEN') || s.includes('WORK')) return 'warning';
  return 'info';
}

const isOpen = (status: string) => /PENDING|OPEN|WORK/i.test(status);

export function OrdersPage() {
  const { data, isLoading, isError, error, refetch } = useOrders();
  const cancel = useCancelOrder();

  return (
    <>
      <PageHeader title="Orders" subtitle="Your simulated order history and working orders." />

      <QueryState
        isLoading={isLoading}
        isError={isError}
        error={error}
        isEmpty={data?.length === 0}
        emptyMessage="No orders yet."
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
                    <TableCell>Type</TableCell>
                    <TableCell align="right">Qty</TableCell>
                    <TableCell align="right">Limit/Stop</TableCell>
                    <TableCell align="right">SL / TP</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>Reason</TableCell>
                    <TableCell>Created</TableCell>
                    <TableCell />
                  </TableRow>
                </TableHead>
                <TableBody>
                  {data?.map((o) => (
                    <TableRow key={o.id} hover>
                      <TableCell sx={{ fontWeight: 700 }}>{o.symbol}</TableCell>
                      <TableCell>
                        <Chip size="small" color={o.side === 'BUY' ? 'success' : 'error'} label={o.side} />
                      </TableCell>
                      <TableCell>{o.type}</TableCell>
                      <TableCell align="right">{formatNumber(o.quantity, 2)}</TableCell>
                      <TableCell align="right">
                        {formatCurrency(o.limitPrice ?? o.stopPrice)}
                      </TableCell>
                      <TableCell align="right">
                        {formatCurrency(o.stopLoss)} / {formatCurrency(o.takeProfit)}
                      </TableCell>
                      <TableCell>
                        <Chip size="small" color={statusColor(o.status)} label={o.status} />
                      </TableCell>
                      <TableCell sx={{ maxWidth: 220 }}>
                        <Box sx={{ whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                          {o.reason ?? '—'}
                        </Box>
                      </TableCell>
                      <TableCell>{formatDateTime(o.createdAt)}</TableCell>
                      <TableCell align="right">
                        {isOpen(o.status) && (
                          <Button
                            size="small"
                            color="error"
                            variant="outlined"
                            onClick={() => cancel.mutate(o.id)}
                            disabled={cancel.isPending}
                          >
                            Cancel
                          </Button>
                        )}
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
