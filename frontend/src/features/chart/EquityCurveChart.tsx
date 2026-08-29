import { useEffect, useRef } from 'react';
import {
  ColorType,
  createChart,
  type AreaData,
  type IChartApi,
  type UTCTimestamp,
} from 'lightweight-charts';
import { Box } from '@mui/material';
import type { EquityPoint } from '../../types';

/** Simple area chart for an equity curve. */
export function EquityCurveChart({ points, height = 260 }: { points: EquityPoint[]; height?: number }) {
  const containerRef = useRef<HTMLDivElement>(null);
  const chartRef = useRef<IChartApi | null>(null);

  useEffect(() => {
    const container = containerRef.current;
    if (!container) return;
    const chart = createChart(container, {
      height,
      layout: {
        background: { type: ColorType.Solid, color: 'transparent' },
        textColor: '#8b949e',
        fontFamily: 'Roboto Mono, monospace',
      },
      grid: {
        vertLines: { color: 'rgba(240,246,252,0.05)' },
        horzLines: { color: 'rgba(240,246,252,0.05)' },
      },
      rightPriceScale: { borderColor: 'rgba(240,246,252,0.1)' },
      timeScale: { borderColor: 'rgba(240,246,252,0.1)', timeVisible: true },
    });
    const series = chart.addAreaSeries({
      lineColor: '#2f81f7',
      topColor: 'rgba(47,129,247,0.4)',
      bottomColor: 'rgba(47,129,247,0.02)',
      lineWidth: 2,
    });
    const data: AreaData[] = points
      .map((p) => ({
        time: (Math.floor(new Date(p.timestamp).getTime() / 1000)) as UTCTimestamp,
        value: p.equity,
      }))
      .sort((a, b) => (a.time as number) - (b.time as number));
    series.setData(data);
    chart.timeScale().fitContent();
    chartRef.current = chart;

    const resize = () => chart.applyOptions({ width: container.clientWidth });
    resize();
    const observer = new ResizeObserver(resize);
    observer.observe(container);
    return () => {
      observer.disconnect();
      chart.remove();
      chartRef.current = null;
    };
  }, [points, height]);

  return <Box ref={containerRef} sx={{ width: '100%', height }} />;
}
