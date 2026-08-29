import { useState } from 'react';
import {
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutline';
import { Link as RouterLink } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { ChangeChip } from '../components/common/ChangeChip';
import { useWatchlistMutations, useWatchlists } from '../hooks/queries';
import { formatCompact, formatCurrency, formatNumber } from '../utils/format';

export function WatchlistPage() {
  const { data, isLoading, isError, error, refetch } = useWatchlists();
  const mutations = useWatchlistMutations();
  const [newListOpen, setNewListOpen] = useState(false);
  const [listName, setListName] = useState('');
  const [symbolInputs, setSymbolInputs] = useState<Record<string, string>>({});

  const createList = () => {
    if (!listName.trim()) return;
    mutations.create.mutate(listName.trim(), { onSuccess: () => setNewListOpen(false) });
    setListName('');
  };

  const addSymbol = (id: string) => {
    const symbol = symbolInputs[id]?.trim().toUpperCase();
    if (!symbol) return;
    mutations.addItem.mutate({ id, symbol });
    setSymbolInputs((s) => ({ ...s, [id]: '' }));
  };

  return (
    <>
      <PageHeader
        title="Watchlists"
        subtitle="Track the names you're following and their live status."
        action={
          <Button startIcon={<AddIcon />} variant="contained" onClick={() => setNewListOpen(true)}>
            New watchlist
          </Button>
        }
      />

      <QueryState
        isLoading={isLoading}
        isError={isError}
        error={error}
        isEmpty={data?.length === 0}
        emptyMessage="No watchlists yet. Create one to start tracking symbols."
        onRetry={refetch}
      >
        <Stack spacing={3}>
          {data?.map((list) => (
            <Card key={list.id}>
              <CardContent>
                <Stack direction="row" justifyContent="space-between" alignItems="center" mb={1}>
                  <Typography variant="h6">{list.name}</Typography>
                  <IconButton
                    aria-label="delete watchlist"
                    onClick={() => mutations.remove.mutate(list.id)}
                    size="small"
                  >
                    <DeleteOutlineIcon fontSize="small" />
                  </IconButton>
                </Stack>

                <Stack direction="row" spacing={1} mb={2}>
                  <TextField
                    size="small"
                    placeholder="Add symbol e.g. AAPL"
                    value={symbolInputs[list.id] ?? ''}
                    onChange={(e) => setSymbolInputs((s) => ({ ...s, [list.id]: e.target.value }))}
                    onKeyDown={(e) => e.key === 'Enter' && addSymbol(list.id)}
                  />
                  <Button variant="outlined" onClick={() => addSymbol(list.id)}>
                    Add
                  </Button>
                </Stack>

                {list.items.length === 0 ? (
                  <Typography color="text.secondary" variant="body2">
                    No symbols yet.
                  </Typography>
                ) : (
                  <Box sx={{ overflowX: 'auto' }}>
                    <Table size="small">
                      <TableHead>
                        <TableRow>
                          <TableCell>Symbol</TableCell>
                          <TableCell align="right">Last</TableCell>
                          <TableCell align="right">Change</TableCell>
                          <TableCell align="right">Volume</TableCell>
                          <TableCell align="right">Rel. vol</TableCell>
                          <TableCell align="right">ATR</TableCell>
                          <TableCell>Trend</TableCell>
                          <TableCell>Signal</TableCell>
                          <TableCell />
                        </TableRow>
                      </TableHead>
                      <TableBody>
                        {list.items.map((item) => (
                          <TableRow key={item.symbol} hover>
                            <TableCell>
                              <RouterLink to={`/chart/${item.symbol}`} style={{ fontWeight: 700 }}>
                                {item.symbol}
                              </RouterLink>
                            </TableCell>
                            <TableCell align="right" sx={{ fontFamily: 'monospace' }}>
                              {formatCurrency(item.last)}
                            </TableCell>
                            <TableCell align="right">
                              <ChangeChip value={item.changePercent} />
                            </TableCell>
                            <TableCell align="right">{formatCompact(item.volume)}</TableCell>
                            <TableCell align="right">{formatNumber(item.relativeVolume, 2)}×</TableCell>
                            <TableCell align="right">{formatNumber(item.atr)}</TableCell>
                            <TableCell>
                              <Chip size="small" variant="outlined" label={item.trend} />
                            </TableCell>
                            <TableCell>
                              <Chip size="small" label={item.signalStatus} />
                            </TableCell>
                            <TableCell align="right">
                              <IconButton
                                size="small"
                                aria-label={`remove ${item.symbol}`}
                                onClick={() =>
                                  mutations.removeItem.mutate({ id: list.id, symbol: item.symbol })
                                }
                              >
                                <DeleteOutlineIcon fontSize="small" />
                              </IconButton>
                            </TableCell>
                          </TableRow>
                        ))}
                      </TableBody>
                    </Table>
                  </Box>
                )}
              </CardContent>
            </Card>
          ))}
        </Stack>
      </QueryState>

      <Dialog open={newListOpen} onClose={() => setNewListOpen(false)} fullWidth maxWidth="xs">
        <DialogTitle>New watchlist</DialogTitle>
        <DialogContent>
          <TextField
            autoFocus
            fullWidth
            label="Name"
            value={listName}
            onChange={(e) => setListName(e.target.value)}
            sx={{ mt: 1 }}
          />
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setNewListOpen(false)} color="inherit">
            Cancel
          </Button>
          <Button variant="contained" onClick={createList}>
            Create
          </Button>
        </DialogActions>
      </Dialog>
    </>
  );
}
