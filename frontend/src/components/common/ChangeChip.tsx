import { Box } from '@mui/material';
import ArrowDropUpIcon from '@mui/icons-material/ArrowDropUp';
import ArrowDropDownIcon from '@mui/icons-material/ArrowDropDown';
import { formatPercent, pnlColor } from '../../utils/format';

interface ChangeChipProps {
  value: number | null | undefined;
  digits?: number;
}

/** Coloured up/down percentage indicator. */
export function ChangeChip({ value, digits = 2 }: ChangeChipProps) {
  const color = pnlColor(value);
  const up = (value ?? 0) > 0;
  const down = (value ?? 0) < 0;
  return (
    <Box component="span" sx={{ display: 'inline-flex', alignItems: 'center', color, fontWeight: 600 }}>
      {up && <ArrowDropUpIcon fontSize="small" />}
      {down && <ArrowDropDownIcon fontSize="small" />}
      {formatPercent(value, digits)}
    </Box>
  );
}
