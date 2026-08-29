import { useMemo, useState } from 'react';
import {
  Box,
  Card,
  CardContent,
  Chip,
  MenuItem,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import { Link as RouterLink } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useEducation } from '../hooks/queries';

export function EducationPage() {
  const { data, isLoading, isError, error, refetch } = useEducation();
  const [category, setCategory] = useState('all');

  const categories = useMemo(
    () => Array.from(new Set(data?.map((a) => a.category) ?? [])),
    [data],
  );
  const filtered = data?.filter((a) => category === 'all' || a.category === category) ?? [];

  return (
    <>
      <PageHeader
        title="Education"
        subtitle="Build your foundation before you risk (even simulated) capital."
        action={
          <TextField
            select
            size="small"
            label="Category"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            sx={{ minWidth: 180 }}
          >
            <MenuItem value="all">All categories</MenuItem>
            {categories.map((c) => (
              <MenuItem key={c} value={c}>
                {c}
              </MenuItem>
            ))}
          </TextField>
        }
      />

      <QueryState
        isLoading={isLoading}
        isError={isError}
        error={error}
        isEmpty={filtered.length === 0}
        emptyMessage="No articles found."
        onRetry={refetch}
      >
        <Box
          sx={{
            display: 'grid',
            gridTemplateColumns: { xs: '1fr', md: '1fr 1fr', lg: '1fr 1fr 1fr' },
            gap: 2,
          }}
        >
          {filtered.map((a) => (
            <Card
              key={a.slug}
              component={RouterLink}
              to={`/education/${a.slug}`}
              sx={{ textDecoration: 'none', '&:hover': { borderColor: 'primary.main' } }}
            >
              <CardContent>
                <Stack direction="row" spacing={1} mb={1}>
                  <Chip size="small" label={a.category} color="info" variant="outlined" />
                  <Chip size="small" label={a.level} />
                </Stack>
                <Typography variant="h6">{a.title}</Typography>
                <Typography variant="body2" color="text.secondary" mt={1}>
                  {a.summary}
                </Typography>
              </CardContent>
            </Card>
          ))}
        </Box>
      </QueryState>
    </>
  );
}
