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
  Grid,
  Pagination,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useCreateJournalEntry, useJournal } from '../hooks/queries';
import { getApiErrorMessage } from '../services/apiClient';
import { formatCurrency, formatDateTime, formatNumber, pnlColor } from '../utils/format';
import type { JournalEntryInput, Side } from '../types';

const PAGE_SIZE = 10;

const emptyEntry: JournalEntryInput = {
  symbol: '',
  side: 'LONG',
  strategyId: null,
  setup: '',
  entryReason: '',
  exitReason: '',
  emotionalState: '',
  marketConditions: '',
  mistakes: '',
  whatWentWell: '',
  notes: '',
  screenshotUrl: null,
  plannedRisk: 0,
  actualRisk: 0,
  rMultiple: 0,
  pnl: 0,
  tradedAt: new Date().toISOString().slice(0, 16),
};

export function JournalPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading, isError, error, refetch } = useJournal(page, PAGE_SIZE);
  const create = useCreateJournalEntry();
  const [open, setOpen] = useState(false);
  const [entry, setEntry] = useState<JournalEntryInput>(emptyEntry);

  const save = () => {
    create.mutate(
      { ...entry, tradedAt: new Date(entry.tradedAt).toISOString() },
      {
        onSuccess: () => {
          setOpen(false);
          setEntry(emptyEntry);
        },
      },
    );
  };

  const field = (label: string, key: keyof JournalEntryInput, multiline = false) => (
    <TextField
      label={label}
      size="small"
      fullWidth
      multiline={multiline}
      minRows={multiline ? 2 : undefined}
      value={(entry[key] as string) ?? ''}
      onChange={(e) => setEntry((s) => ({ ...s, [key]: e.target.value }))}
    />
  );

  return (
    <>
      <PageHeader
        title="Trade journal"
        subtitle="Reflect on every trade — this is where real improvement happens."
        action={
          <Button startIcon={<AddIcon />} variant="contained" onClick={() => setOpen(true)}>
            New entry
          </Button>
        }
      />

      <QueryState
        isLoading={isLoading}
        isError={isError}
        error={error}
        isEmpty={data?.content.length === 0}
        emptyMessage="No journal entries yet. Reflection is the fastest way to learn."
        onRetry={refetch}
      >
        <Stack spacing={2}>
          {data?.content.map((j) => (
            <Card key={j.id}>
              <CardContent>
                <Stack direction="row" justifyContent="space-between" alignItems="center" mb={1}>
                  <Stack direction="row" spacing={1} alignItems="center">
                    <Chip size="small" color={j.side === 'LONG' ? 'success' : 'error'} label={j.side} />
                    <Typography variant="h6">{j.symbol}</Typography>
                    <Typography variant="caption" color="text.secondary">
                      {formatDateTime(j.tradedAt)}
                    </Typography>
                  </Stack>
                  <Stack direction="row" spacing={2}>
                    <Typography sx={{ color: pnlColor(j.pnl), fontWeight: 700 }}>
                      {formatCurrency(j.pnl)}
                    </Typography>
                    <Typography sx={{ color: pnlColor(j.rMultiple) }}>
                      {formatNumber(j.rMultiple, 2)}R
                    </Typography>
                  </Stack>
                </Stack>
                <Grid container spacing={1}>
                  {j.setup && <Detail label="Setup" value={j.setup} />}
                  {j.entryReason && <Detail label="Entry reason" value={j.entryReason} />}
                  {j.exitReason && <Detail label="Exit reason" value={j.exitReason} />}
                  {j.emotionalState && <Detail label="Emotional state" value={j.emotionalState} />}
                  {j.mistakes && <Detail label="Mistakes" value={j.mistakes} />}
                  {j.whatWentWell && <Detail label="What went well" value={j.whatWentWell} />}
                </Grid>
              </CardContent>
            </Card>
          ))}
        </Stack>

        {data && data.totalPages > 1 && (
          <Box display="flex" justifyContent="center" mt={3}>
            <Pagination
              count={data.totalPages}
              page={page + 1}
              onChange={(_, p) => setPage(p - 1)}
              color="primary"
            />
          </Box>
        )}
      </QueryState>

      <Dialog open={open} onClose={() => setOpen(false)} maxWidth="md" fullWidth>
        <DialogTitle>New journal entry</DialogTitle>
        <DialogContent dividers>
          <Grid container spacing={2}>
            <Grid item xs={6} sm={3}>
              <TextField
                label="Symbol"
                size="small"
                fullWidth
                value={entry.symbol}
                onChange={(e) => setEntry((s) => ({ ...s, symbol: e.target.value.toUpperCase() }))}
              />
            </Grid>
            <Grid item xs={6} sm={3}>
              <TextField
                select
                label="Side"
                size="small"
                fullWidth
                SelectProps={{ native: true }}
                value={entry.side}
                onChange={(e) => setEntry((s) => ({ ...s, side: e.target.value as Side }))}
              >
                <option value="LONG">LONG</option>
                <option value="SHORT">SHORT</option>
              </TextField>
            </Grid>
            <Grid item xs={6} sm={3}>
              <TextField
                label="P&L"
                type="number"
                size="small"
                fullWidth
                value={entry.pnl}
                onChange={(e) => setEntry((s) => ({ ...s, pnl: Number(e.target.value) }))}
              />
            </Grid>
            <Grid item xs={6} sm={3}>
              <TextField
                label="R multiple"
                type="number"
                size="small"
                fullWidth
                value={entry.rMultiple}
                onChange={(e) => setEntry((s) => ({ ...s, rMultiple: Number(e.target.value) }))}
              />
            </Grid>
            <Grid item xs={12} sm={6}>
              <TextField
                label="Traded at"
                type="datetime-local"
                size="small"
                fullWidth
                InputLabelProps={{ shrink: true }}
                value={entry.tradedAt}
                onChange={(e) => setEntry((s) => ({ ...s, tradedAt: e.target.value }))}
              />
            </Grid>
            <Grid item xs={12} sm={6}>{field('Setup', 'setup')}</Grid>
            <Grid item xs={12} sm={6}>{field('Entry reason', 'entryReason', true)}</Grid>
            <Grid item xs={12} sm={6}>{field('Exit reason', 'exitReason', true)}</Grid>
            <Grid item xs={12} sm={6}>{field('Emotional state', 'emotionalState')}</Grid>
            <Grid item xs={12} sm={6}>{field('Market conditions', 'marketConditions')}</Grid>
            <Grid item xs={12} sm={6}>{field('Mistakes', 'mistakes', true)}</Grid>
            <Grid item xs={12} sm={6}>{field('What went well', 'whatWentWell', true)}</Grid>
            <Grid item xs={12}>{field('Notes', 'notes', true)}</Grid>
          </Grid>
          {create.isError && (
            <Typography color="error" variant="body2" mt={1}>
              {getApiErrorMessage(create.error)}
            </Typography>
          )}
        </DialogContent>
        <DialogActions>
          <Button color="inherit" onClick={() => setOpen(false)}>
            Cancel
          </Button>
          <Button variant="contained" onClick={save} disabled={!entry.symbol || create.isPending}>
            Save entry
          </Button>
        </DialogActions>
      </Dialog>
    </>
  );
}

function Detail({ label, value }: { label: string; value: string }) {
  return (
    <Grid item xs={12} sm={6}>
      <Typography variant="caption" color="text.secondary">
        {label}
      </Typography>
      <Typography variant="body2">{value}</Typography>
    </Grid>
  );
}
