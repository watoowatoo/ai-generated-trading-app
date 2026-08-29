import type { ReactNode } from 'react';
import { Card, CardContent, Stack, Typography } from '@mui/material';

interface StatCardProps {
  label: string;
  value: ReactNode;
  helper?: string;
  color?: string;
  icon?: ReactNode;
}

export function StatCard({ label, value, helper, color, icon }: StatCardProps) {
  return (
    <Card sx={{ height: '100%' }}>
      <CardContent>
        <Stack direction="row" justifyContent="space-between" alignItems="flex-start">
          <Typography variant="overline" color="text.secondary">
            {label}
          </Typography>
          {icon}
        </Stack>
        <Typography variant="h5" sx={{ color: color ?? 'text.primary', mt: 0.5 }}>
          {value}
        </Typography>
        {helper && (
          <Typography variant="caption" color="text.secondary">
            {helper}
          </Typography>
        )}
      </CardContent>
    </Card>
  );
}
