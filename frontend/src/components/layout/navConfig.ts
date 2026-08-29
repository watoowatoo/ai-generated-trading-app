import DashboardOutlinedIcon from '@mui/icons-material/DashboardOutlined';
import ShowChartOutlinedIcon from '@mui/icons-material/ShowChartOutlined';
import VisibilityOutlinedIcon from '@mui/icons-material/VisibilityOutlined';
import InsightsOutlinedIcon from '@mui/icons-material/InsightsOutlined';
import CalculateOutlinedIcon from '@mui/icons-material/CalculateOutlined';
import ReceiptLongOutlinedIcon from '@mui/icons-material/ReceiptLongOutlined';
import AccountBalanceWalletOutlinedIcon from '@mui/icons-material/AccountBalanceWalletOutlined';
import TrendingUpOutlinedIcon from '@mui/icons-material/TrendingUpOutlined';
import MenuBookOutlinedIcon from '@mui/icons-material/MenuBookOutlined';
import SettingsOutlinedIcon from '@mui/icons-material/SettingsOutlined';
import ShieldOutlinedIcon from '@mui/icons-material/ShieldOutlined';
import ScienceOutlinedIcon from '@mui/icons-material/ScienceOutlined';
import BookOutlinedIcon from '@mui/icons-material/BookOutlined';
import QueryStatsOutlinedIcon from '@mui/icons-material/QueryStatsOutlined';
import StorefrontOutlinedIcon from '@mui/icons-material/StorefrontOutlined';
import type { SvgIconComponent } from '@mui/icons-material';

export interface NavItem {
  label: string;
  path: string;
  icon: SvgIconComponent;
}

export interface NavSection {
  heading: string;
  items: NavItem[];
}

export const navSections: NavSection[] = [
  {
    heading: 'Overview',
    items: [
      { label: 'Dashboard', path: '/dashboard', icon: DashboardOutlinedIcon },
      { label: 'Markets', path: '/markets', icon: StorefrontOutlinedIcon },
      { label: 'Watchlist', path: '/watchlist', icon: VisibilityOutlinedIcon },
    ],
  },
  {
    heading: 'Analysis',
    items: [
      { label: 'Strategies', path: '/strategies', icon: TrendingUpOutlinedIcon },
      { label: 'Signals', path: '/signals', icon: InsightsOutlinedIcon },
      { label: 'Backtesting', path: '/backtesting', icon: ScienceOutlinedIcon },
    ],
  },
  {
    heading: 'Trading',
    items: [
      { label: 'Trade Planner', path: '/trade-planner', icon: CalculateOutlinedIcon },
      { label: 'Paper Trading', path: '/paper-trading', icon: ShowChartOutlinedIcon },
      { label: 'Positions', path: '/positions', icon: TrendingUpOutlinedIcon },
      { label: 'Orders', path: '/orders', icon: ReceiptLongOutlinedIcon },
      { label: 'Portfolio', path: '/portfolio', icon: AccountBalanceWalletOutlinedIcon },
    ],
  },
  {
    heading: 'Review & Learn',
    items: [
      { label: 'Journal', path: '/journal', icon: BookOutlinedIcon },
      { label: 'Analytics', path: '/analytics', icon: QueryStatsOutlinedIcon },
      { label: 'Risk Management', path: '/risk-management', icon: ShieldOutlinedIcon },
      { label: 'Education', path: '/education', icon: MenuBookOutlinedIcon },
    ],
  },
  {
    heading: 'Account',
    items: [{ label: 'Settings', path: '/settings', icon: SettingsOutlinedIcon }],
  },
];

