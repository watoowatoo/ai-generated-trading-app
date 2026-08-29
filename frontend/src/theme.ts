import { createTheme, responsiveFontSizes } from '@mui/material/styles';

// Dark "trading terminal" theme.
const base = createTheme({
  palette: {
    mode: 'dark',
    primary: { main: '#2f81f7' },
    secondary: { main: '#a371f7' },
    success: { main: '#3fb950' },
    error: { main: '#f85149' },
    warning: { main: '#d29922' },
    info: { main: '#58a6ff' },
    background: {
      default: '#0d1117',
      paper: '#161b22',
    },
    text: {
      primary: '#e6edf3',
      secondary: '#8b949e',
    },
    divider: 'rgba(240,246,252,0.1)',
  },
  shape: { borderRadius: 8 },
  typography: {
    fontFamily: [
      'Inter',
      '-apple-system',
      'BlinkMacSystemFont',
      'Segoe UI',
      'Roboto',
      'Helvetica',
      'Arial',
      'sans-serif',
    ].join(','),
    h4: { fontWeight: 700 },
    h5: { fontWeight: 700 },
    h6: { fontWeight: 600 },
    button: { textTransform: 'none', fontWeight: 600 },
  },
  components: {
    MuiCssBaseline: {
      styleOverrides: {
        body: { scrollbarColor: '#30363d #0d1117' },
      },
    },
    MuiPaper: {
      styleOverrides: {
        root: { backgroundImage: 'none', border: '1px solid rgba(240,246,252,0.08)' },
      },
    },
    MuiCard: {
      defaultProps: { elevation: 0 },
    },
    MuiAppBar: {
      styleOverrides: {
        root: { backgroundImage: 'none' },
      },
    },
    MuiTableCell: {
      styleOverrides: {
        head: { fontWeight: 700, color: '#8b949e' },
      },
    },
  },
});

export const theme = responsiveFontSizes(base);

/** Monospace stack for numeric/price cells. */
export const monoFont = "'Roboto Mono', 'SFMono-Regular', Consolas, monospace";
