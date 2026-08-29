import { Alert, AlertTitle } from '@mui/material';
import InfoOutlinedIcon from '@mui/icons-material/InfoOutlined';

interface DisclaimerProps {
  text: string;
  title?: string;
}

/**
 * Renders an API-provided disclaimer prominently. Used for signals and
 * backtests so users never mistake a rule-based score for a profit promise.
 */
export function Disclaimer({ text, title = 'Important disclaimer' }: DisclaimerProps) {
  if (!text) return null;
  return (
    <Alert severity="warning" icon={<InfoOutlinedIcon />} sx={{ my: 1 }}>
      <AlertTitle>{title}</AlertTitle>
      {text}
    </Alert>
  );
}
