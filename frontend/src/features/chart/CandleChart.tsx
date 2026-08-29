import { useEffect, useRef } from 'react';
import {
  ColorType,
  CrosshairMode,
  LineStyle,
  createChart,
  type CandlestickData,
  type HistogramData,
  type IChartApi,
  type IPriceLine,
  type ISeriesApi,
  type SeriesMarker,
  type Time,
  type UTCTimestamp,
} from 'lightweight-charts';
import { Box } from '@mui/material';
import type { Candle, Signal } from '../../types';

export interface PriceOverlay {
  price: number;
  color: string;
  title: string;
}

interface CandleChartProps {
  candles: Candle[];
  overlays?: PriceOverlay[];
  signals?: Signal[];
  height?: number;
}

/** TradingView Lightweight Charts candlestick + volume renderer. */
export function CandleChart({ candles, overlays = [], signals = [], height = 460 }: CandleChartProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const chartRef = useRef<IChartApi | null>(null);
  const candleSeriesRef = useRef<ISeriesApi<'Candlestick'> | null>(null);
  const volumeSeriesRef = useRef<ISeriesApi<'Histogram'> | null>(null);
  const priceLinesRef = useRef<IPriceLine[]>([]);

  // Create the chart once.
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
      crosshair: { mode: CrosshairMode.Normal },
      rightPriceScale: { borderColor: 'rgba(240,246,252,0.1)' },
      timeScale: { borderColor: 'rgba(240,246,252,0.1)', timeVisible: true, secondsVisible: false },
    });

    const candleSeries = chart.addCandlestickSeries({
      upColor: '#3fb950',
      downColor: '#f85149',
      borderVisible: false,
      wickUpColor: '#3fb950',
      wickDownColor: '#f85149',
    });

    const volumeSeries = chart.addHistogramSeries({
      priceFormat: { type: 'volume' },
      priceScaleId: 'volume',
    });
    volumeSeries.priceScale().applyOptions({ scaleMargins: { top: 0.8, bottom: 0 } });

    chartRef.current = chart;
    candleSeriesRef.current = candleSeries;
    volumeSeriesRef.current = volumeSeries;

    const resize = () => chart.applyOptions({ width: container.clientWidth });
    resize();
    const observer = new ResizeObserver(resize);
    observer.observe(container);

    return () => {
      observer.disconnect();
      chart.remove();
      chartRef.current = null;
      candleSeriesRef.current = null;
      volumeSeriesRef.current = null;
      priceLinesRef.current = [];
    };
  }, [height]);

  // Push candle + volume data.
  useEffect(() => {
    const candleSeries = candleSeriesRef.current;
    const volumeSeries = volumeSeriesRef.current;
    if (!candleSeries || !volumeSeries) return;

    const candleData: CandlestickData[] = candles.map((c) => ({
      time: c.time as UTCTimestamp,
      open: c.open,
      high: c.high,
      low: c.low,
      close: c.close,
    }));
    const volumeData: HistogramData[] = candles.map((c) => ({
      time: c.time as UTCTimestamp,
      value: c.volume,
      color: c.close >= c.open ? 'rgba(63,185,80,0.4)' : 'rgba(248,81,73,0.4)',
    }));

    candleSeries.setData(candleData);
    volumeSeries.setData(volumeData);
    chartRef.current?.timeScale().fitContent();
  }, [candles]);

  // Draw entry/stop/target price lines.
  useEffect(() => {
    const candleSeries = candleSeriesRef.current;
    if (!candleSeries) return;
    priceLinesRef.current.forEach((line) => candleSeries.removePriceLine(line));
    priceLinesRef.current = overlays.map((o) =>
      candleSeries.createPriceLine({
        price: o.price,
        color: o.color,
        lineWidth: 2,
        lineStyle: LineStyle.Dashed,
        axisLabelVisible: true,
        title: o.title,
      }),
    );
  }, [overlays]);

  // Signal markers.
  useEffect(() => {
    const candleSeries = candleSeriesRef.current;
    if (!candleSeries) return;
    const markers: SeriesMarker<Time>[] = signals.map((s) => {
      const long = s.side === 'LONG';
      return {
        time: (Math.floor(new Date(s.generatedAt).getTime() / 1000) || candles[0]?.time || 0) as UTCTimestamp,
        position: long ? 'belowBar' : 'aboveBar',
        color: long ? '#3fb950' : '#f85149',
        shape: long ? 'arrowUp' : 'arrowDown',
        text: s.label ?? s.strategyName,
      };
    });
    candleSeries.setMarkers(markers);
  }, [signals, candles]);

  return <Box ref={containerRef} sx={{ width: '100%', height }} />;
}
