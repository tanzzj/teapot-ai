import { useEffect, useMemo, useRef, useState } from 'react';
import { theme } from 'antd';
import type { EChartsCoreOption, EChartsType } from './echarts';

export interface ChartPoint {
  label: string;
  value: number;
}

export interface EChartsChartProps {
  kind: 'line' | 'bar';
  title?: string;
  points: ChartPoint[];
  unit?: string;
  color?: string;
  height?: number;
  smooth?: boolean;
  showArea?: boolean;
}

export function EChartsChart({
  kind,
  title,
  points,
  unit,
  color,
  height,
  smooth = true,
  showArea = true,
}: EChartsChartProps) {
  const { token } = theme.useToken();
  const containerRef = useRef<HTMLDivElement>(null);
  const [loadError, setLoadError] = useState(false);
  const data = useMemo(
    () =>
      points.filter(
        (point): point is ChartPoint =>
          !!point &&
          typeof point.label === 'string' &&
          typeof point.value === 'number' &&
          Number.isFinite(point.value),
      ),
    [points],
  );
  const chartHeight = Math.max(160, Math.min(480, height ?? 240));

  useEffect(() => {
    if (!containerRef.current || data.length === 0) return;
    setLoadError(false);
    let disposed = false;
    let chart: EChartsType | undefined;
    let observer: ResizeObserver | undefined;

    const option: EChartsCoreOption = {
      animationDuration: 300,
      grid: { left: 4, right: 12, top: 20, bottom: 4, containLabel: true },
      tooltip: {
        trigger: 'axis',
        confine: true,
        backgroundColor: token.colorBgContainer,
        borderColor: token.colorBorder,
        textStyle: { color: token.colorText, fontSize: 12 },
      },
      xAxis: {
        type: 'category',
        data: data.map((point) => point.label),
        boundaryGap: kind === 'bar',
        axisLine: { lineStyle: { color: token.colorBorder } },
        axisTick: { show: false },
        axisLabel: { color: token.colorTextSecondary, fontSize: 11 },
      },
      yAxis: {
        type: 'value',
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: token.colorTextSecondary, fontSize: 11 },
        splitLine: { lineStyle: { color: token.colorBorder, type: 'dashed' } },
      },
      series: [
        {
          name: title ? `${title}${unit ? `（${unit}）` : ''}` : unit,
          type: kind,
          data: data.map((point) => point.value),
          color: color || token.colorPrimary,
          smooth: kind === 'line' && smooth,
          showSymbol: data.length <= 40,
          symbolSize: 6,
          lineStyle: { width: 2 },
          itemStyle: { color: color || token.colorPrimary },
          areaStyle: kind === 'line' && showArea ? { opacity: 0.12 } : undefined,
          barMaxWidth: 40,
          emphasis: { focus: 'series' },
        },
      ],
    };

    import('./echarts')
      .then(({ init }) => {
        if (disposed || !containerRef.current) return;
        chart = init(containerRef.current, undefined, { renderer: 'svg' });
        chart.setOption(option, true);
        if (typeof ResizeObserver !== 'undefined') {
          observer = new ResizeObserver(() => chart?.resize());
          observer.observe(containerRef.current);
        }
      })
      .catch(() => {
        if (!disposed) setLoadError(true);
      });

    return () => {
      disposed = true;
      observer?.disconnect();
      chart?.dispose();
    };
  }, [
    kind,
    title,
    unit,
    color,
    chartHeight,
    smooth,
    showArea,
    data,
    token.colorBgContainer,
    token.colorBorder,
    token.colorText,
    token.colorTextSecondary,
    token.colorPrimary,
  ]);

  return (
    <div style={{ width: '100%', minWidth: 0 }}>
      {title ? (
        <div style={{ fontSize: 13, fontWeight: 600, color: token.colorText, marginBottom: 8 }}>
          {title}
        </div>
      ) : null}
      {data.length === 0 ? (
        <div
          style={{
            height: chartHeight,
            display: 'grid',
            placeItems: 'center',
            color: token.colorTextSecondary,
            fontSize: 12,
            border: `1px dashed ${token.colorBorder}`,
            borderRadius: token.borderRadius,
          }}
        >
          暂无数据
        </div>
      ) : loadError ? (
        <div
          role="alert"
          style={{
            maxHeight: 220,
            overflow: 'auto',
            padding: 12,
            color: '#cf1322',
            fontSize: 12,
            border: `1px solid ${token.colorBorder}`,
            borderRadius: token.borderRadius,
          }}
        >
          图表加载失败
          <div style={{ marginTop: 6, color: token.colorTextSecondary }}>
            {data.map((point) => `${point.label}: ${point.value}${unit ?? ''}`).join('；')}
          </div>
        </div>
      ) : (
        <div
          ref={containerRef}
          role="img"
          aria-label={title ? `${title}${kind === 'line' ? '折线图' : '柱状图'}` : kind === 'line' ? '折线图' : '柱状图'}
          style={{ width: '100%', height: chartHeight }}
        />
      )}
    </div>
  );
}
