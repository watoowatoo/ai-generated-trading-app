import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  Divider,
  Grid,
  List,
  ListItem,
  ListItemIcon,
  ListItemText,
  Stack,
  Typography,
} from '@mui/material';
import CheckIcon from '@mui/icons-material/Check';
import CloseIcon from '@mui/icons-material/Close';
import WarningAmberIcon from '@mui/icons-material/WarningAmber';
import SchoolOutlinedIcon from '@mui/icons-material/SchoolOutlined';
import { Link as RouterLink, useParams } from 'react-router-dom';
import { PageHeader } from '../components/common/PageHeader';
import { QueryState } from '../components/common/QueryState';
import { useStrategy } from '../hooks/queries';

function BulletList({ items, icon }: { items: string[]; icon: React.ReactNode }) {
  return (
    <List dense disablePadding>
      {items.map((item) => (
        <ListItem key={item} disableGutters>
          <ListItemIcon sx={{ minWidth: 32 }}>{icon}</ListItemIcon>
          <ListItemText primary={item} primaryTypographyProps={{ variant: 'body2' }} />
        </ListItem>
      ))}
    </List>
  );
}

export function StrategyDetailPage() {
  const { id = '' } = useParams();
  const { data, isLoading, isError, error, refetch } = useStrategy(id);

  return (
    <>
      <PageHeader
        title={data?.name ?? 'Strategy'}
        subtitle={data?.description}
        action={
          <Button component={RouterLink} to="/strategies" variant="outlined">
            All strategies
          </Button>
        }
      />

      <QueryState isLoading={isLoading} isError={isError} error={error} onRetry={refetch}>
        {data && (
          <Grid container spacing={3}>
            <Grid item xs={12} md={8}>
              <Stack spacing={3}>
                <Card>
                  <CardContent>
                    <Typography variant="h6" gutterBottom>
                      Entry conditions
                    </Typography>
                    <BulletList items={data.entryConditions} icon={<CheckIcon color="success" fontSize="small" />} />
                    <Divider sx={{ my: 2 }} />
                    <Typography variant="h6" gutterBottom>
                      Exit conditions
                    </Typography>
                    <BulletList items={data.exitConditions} icon={<CloseIcon color="error" fontSize="small" />} />
                  </CardContent>
                </Card>

                <Card>
                  <CardContent>
                    <Grid container spacing={2}>
                      <Grid item xs={12} sm={6}>
                        <Typography variant="subtitle2" color="text.secondary">
                          Stop-loss methodology
                        </Typography>
                        <Typography variant="body2" mb={2}>
                          {data.stopLossMethodology}
                        </Typography>
                      </Grid>
                      <Grid item xs={12} sm={6}>
                        <Typography variant="subtitle2" color="text.secondary">
                          Take-profit methodology
                        </Typography>
                        <Typography variant="body2">{data.takeProfitMethodology}</Typography>
                      </Grid>
                    </Grid>
                  </CardContent>
                </Card>

                {data.exampleTrades.length > 0 && (
                  <Card>
                    <CardContent>
                      <Typography variant="h6" gutterBottom>
                        Example trades
                      </Typography>
                      <Stack spacing={2}>
                        {data.exampleTrades.map((t) => (
                          <Box key={t.title}>
                            <Typography variant="subtitle2">{t.title}</Typography>
                            <Typography variant="body2" color="text.secondary">
                              {t.description}
                            </Typography>
                            <Chip size="small" label={t.outcomeNote} sx={{ mt: 0.5 }} />
                          </Box>
                        ))}
                      </Stack>
                    </CardContent>
                  </Card>
                )}
              </Stack>
            </Grid>

            <Grid item xs={12} md={4}>
              <Stack spacing={3}>
                <Card sx={{ borderColor: 'info.main' }}>
                  <CardContent>
                    <Stack direction="row" spacing={1} alignItems="center" mb={1}>
                      <SchoolOutlinedIcon color="info" />
                      <Typography variant="h6">Learn before using</Typography>
                    </Stack>
                    <Alert severity="info" sx={{ mb: 1 }}>
                      Understand each of these before trading this strategy — even with paper money.
                    </Alert>
                    <BulletList items={data.learnBeforeUsing} icon={<SchoolOutlinedIcon color="info" fontSize="small" />} />
                  </CardContent>
                </Card>

                <Card>
                  <CardContent>
                    <Typography variant="subtitle1" gutterBottom>
                      Preferred conditions
                    </Typography>
                    <Stack direction="row" flexWrap="wrap" gap={0.5} mb={2}>
                      {data.preferredMarketConditions.map((c) => (
                        <Chip key={c} size="small" color="success" variant="outlined" label={c} />
                      ))}
                    </Stack>
                    <Typography variant="subtitle1" gutterBottom>
                      Avoid when
                    </Typography>
                    <BulletList items={data.avoidWhen} icon={<WarningAmberIcon color="warning" fontSize="small" />} />
                  </CardContent>
                </Card>

                <Card>
                  <CardContent>
                    <Typography variant="subtitle1" gutterBottom>
                      Risk considerations
                    </Typography>
                    <BulletList items={data.riskConsiderations} icon={<WarningAmberIcon color="error" fontSize="small" />} />
                  </CardContent>
                </Card>
              </Stack>
            </Grid>
          </Grid>
        )}
      </QueryState>
    </>
  );
}
