import { Chip, Stack, Tooltip } from '@mui/material';
import ScienceOutlinedIcon from '@mui/icons-material/ScienceOutlined';
import SensorsOutlinedIcon from '@mui/icons-material/SensorsOutlined';
import { useMarketOverview } from '../../hooks/queries';

/**
 * Persistent safety badges. `MODE: PAPER TRADING` is always shown; the
 * market-data quality badge reflects whatever the API reports (e.g.
 * `SIMULATED DATA`).
 */
export function ModeBadges() {
  const { data } = useMarketOverview();
  const quality = data?.dataQuality ?? 'SIMULATED DATA';

  return (
    <Stack direction="row" spacing={1} alignItems="center">
      <Tooltip title="All orders are simulated. No real money is ever at risk.">
        <Chip
          size="small"
          color="warning"
          icon={<ScienceOutlinedIcon />}
          label="MODE: PAPER TRADING"
          sx={{ fontWeight: 700 }}
        />
      </Tooltip>
      <Tooltip title="Quality of the market data feed reported by the backend.">
        <Chip
          size="small"
          variant="outlined"
          color="info"
          icon={<SensorsOutlinedIcon />}
          label={quality}
          sx={{ fontWeight: 700 }}
        />
      </Tooltip>
    </Stack>
  );
}
