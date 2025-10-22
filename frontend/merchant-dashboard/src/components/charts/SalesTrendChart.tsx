/**
 * 销售趋势图表组件
 * 显示销售趋势数据的折线图
 */

import React, { useEffect, useRef, useState } from 'react';
import { Card, Spin, Alert, Select, Button, Tooltip, Space } from 'antd';
import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip as RechartsTooltip,
  Legend,
  ResponsiveContainer,
  Area,
  AreaChart
} from 'recharts';
import {
  DownloadOutlined,
  FullscreenOutlined,
  SettingOutlined,
  ReloadOutlined
} from '@ant-design/icons';

import analyticsService from '@/services/analyticsService';
import { SalesTrend, PeriodType, ChartConfig } from '@/types/analytics';
import dayjs from 'dayjs';
import './SalesTrendChart.css';

const { Option } = Select;

interface SalesTrendChartProps {
  merchantId: number;
  dateRange: [string, string];
  height?: number;
  showComparison?: boolean;
  className?: string;
}

const SalesTrendChart: React.FC<SalesTrendChartProps> = ({
  merchantId,
  dateRange,
  height = 400,
  showComparison = false,
  className
}) => {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [trendData, setTrendData] = useState<SalesTrend[]>([]);
  const [comparisonData, setComparisonData] = useState<SalesTrend[]>([]);
  const [periodType, setPeriodType] = useState<PeriodType>('day');
  const [chartType, setChartType] = useState<'line' | 'area'>('line');
  const [refreshing, setRefreshing] = useState(false);

  const chartRef = useRef<HTMLDivElement>(null);

  // 加载趋势数据
  const loadTrendData = async () => {
    try {
      setLoading(true);
      setError(null);

      const response = await analyticsService.getSalesTrend({
        merchantId,
        startDate: dateRange[0],
        endDate: dateRange[1],
        periodType,
        comparisonEnabled: showComparison
      });

      if (response.success && response.data) {
        setTrendData(response.data);
      } else {
        setError(response.message || '加载趋势数据失败');
      }

      // 如果启用对比，加载对比数据
      if (showComparison) {
        const daysDiff = dayjs(dateRange[1]).diff(dayjs(dateRange[0]), 'day');
        const comparisonStartDate = dayjs(dateRange[0])
          .subtract(daysDiff, 'day')
          .format('YYYY-MM-DD');
        const comparisonEndDate = dayjs(dateRange[0])
          .subtract(1, 'day')
          .format('YYYY-MM-DD');

        const comparisonResponse = await analyticsService.getSalesTrend({
          merchantId,
          startDate: comparisonStartDate,
          endDate: comparisonEndDate,
          periodType,
          comparisonEnabled: false
        });

        if (comparisonResponse.success && comparisonResponse.data) {
          setComparisonData(comparisonResponse.data);
        }
      } else {
        setComparisonData([]);
      }
    } catch (err: any) {
      console.error('Failed to load trend data:', err);
      setError(err.message || '网络错误，请稍后重试');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  // 刷新数据
  const handleRefresh = async () => {
    setRefreshing(true);
    await loadTrendData();
  };

  // 切换图表类型
  const handleChartTypeChange = (type: 'line' | 'area') => {
    setChartType(type);
  };

  // 下载图表
  const handleDownload = () => {
    // 实现图表下载功能
    console.log('Download chart');
  };

  // 全屏显示
  const handleFullscreen = () => {
    if (chartRef.current) {
      if (chartRef.current.requestFullscreen) {
        chartRef.current.requestFullscreen();
      } else if ((chartRef.current as any).webkitRequestFullscreen) {
        (chartRef.current as any).webkitRequestFullscreen();
      }
    }
  };

  // 格式化金额
  const formatCurrency = (value: number) => {
    return new Intl.NumberFormat('zh-CN', {
      style: 'currency',
      currency: 'CNY',
      minimumFractionDigits: 0,
      maximumFractionDigits: 0
    }).format(value);
  };

  // 自定义Tooltip
  const CustomTooltip = ({ active, payload, label }: any) => {
    if (active && payload && payload.length) {
      return (
        <div className="sales-trend-chart-tooltip">
          <div className="tooltip-title">{label}</div>
          {payload.map((entry: any, index: number) => (
            <div key={index} className="tooltip-item">
              <div
                className="tooltip-color"
                style={{ backgroundColor: entry.color }}
              />
              <span className="tooltip-label">{entry.name}:</span>
              <span className="tooltip-value">
                {entry.dataKey === 'orderCount'
                  ? entry.value
                  : formatCurrency(entry.value)
                }
              </span>
            </div>
          ))}
        </div>
      );
    }
    return null;
  };

  // 格式化Y轴标签
  const formatYAxisLabel = (value: string) => {
    const num = parseFloat(value);
    if (num >= 10000) {
      return `${(num / 10000).toFixed(1)}万`;
    }
    if (num >= 1000) {
      return `${(num / 1000).toFixed(1)}k`;
    }
    return num.toString();
  };

  // 合并当前数据和对比数据
  const mergedData = trendData.map((item, index) => {
    const comparisonItem = comparisonData[index];
    return {
      ...item,
      comparisonOrderCount: comparisonItem?.orderCount || 0,
      comparisonTotalAmount: comparisonItem?.totalAmount || 0,
      comparisonPaidAmount: comparisonItem?.paidAmount || 0
    };
  });

  useEffect(() => {
    loadTrendData();
  }, [merchantId, dateRange, periodType, showComparison]);

  const ChartComponent = chartType === 'area' ? AreaChart : LineChart;
  const DataComponent = chartType === 'area' ? Area : Line;

  return (
    <div className={`sales-trend-chart ${className || ''}`} ref={chartRef}>
      <Card
        title="销售趋势"
        className="sales-trend-chart-card"
        extra={
          <Space>
            <Select
              value={periodType}
              onChange={setPeriodType}
              style={{ width: 120 }}
            >
              <Option value="day">按天</Option>
              <Option value="week">按周</Option>
              <Option value="month">按月</Option>
            </Select>

            <Select
              value={chartType}
              onChange={handleChartTypeChange}
              style={{ width: 100 }}
            >
              <Option value="line">折线图</Option>
              <Option value="area">面积图</Option>
            </Select>

            <Tooltip title="刷新数据">
              <Button
                icon={<ReloadOutlined />}
                onClick={handleRefresh}
                loading={refreshing}
              />
            </Tooltip>

            <Tooltip title="下载图表">
              <Button
                icon={<DownloadOutlined />}
                onClick={handleDownload}
              />
            </Tooltip>

            <Tooltip title="全屏显示">
              <Button
                icon={<FullscreenOutlined />}
                onClick={handleFullscreen}
              />
            </Tooltip>
          </Space>
        }
      >
        {loading ? (
          <div className="sales-trend-chart-loading">
            <Spin size="large" tip="加载趋势数据中..." />
          </div>
        ) : error ? (
          <div className="sales-trend-chart-error">
            <Alert
              message="加载失败"
              description={error}
              type="error"
              showIcon
              action={
                <Button size="small" onClick={handleRefresh}>
                  重试
                </Button>
              }
            />
          </div>
        ) : (
          <div className="sales-trend-chart-content">
            <ResponsiveContainer width="100%" height={height}>
              <ChartComponent
                data={mergedData}
                margin={{
                  top: 5,
                  right: 30,
                  left: 20,
                  bottom: 5,
                }}
              >
                <CartesianGrid strokeDasharray="3 3" stroke="#f0f0f0" />
                <XAxis
                  dataKey="period"
                  tick={{ fontSize: 12 }}
                  tickLine={{ stroke: '#e8e8e8' }}
                />
                <YAxis
                  yAxisId="amount"
                  orientation="left"
                  tickFormatter={formatYAxisLabel}
                  tick={{ fontSize: 12 }}
                  tickLine={{ stroke: '#e8e8e8' }}
                />
                <YAxis
                  yAxisId="count"
                  orientation="right"
                  tickFormatter={formatYAxisLabel}
                  tick={{ fontSize: 12 }}
                  tickLine={{ stroke: '#e8e8e8' }}
                />
                <RechartsTooltip content={<CustomTooltip />} />
                <Legend />

                {/* 订单数量 */}
                <DataComponent
                  yAxisId="count"
                  type="monotone"
                  dataKey="orderCount"
                  stroke="#1890ff"
                  fill="#1890ff"
                  fillOpacity={0.3}
                  strokeWidth={2}
                  name="订单数"
                  dot={{ r: 4 }}
                  activeDot={{ r: 6 }}
                />

                {/* 对比订单数量 */}
                {showComparison && comparisonData.length > 0 && (
                  <DataComponent
                    yAxisId="count"
                    type="monotone"
                    dataKey="comparisonOrderCount"
                    stroke="#ff7875"
                    fill="#ff7875"
                    fillOpacity={0.1}
                    strokeWidth={2}
                    strokeDasharray="5 5"
                    name="上期订单数"
                    dot={{ r: 3 }}
                  />
                )}

                {/* 总金额 */}
                <DataComponent
                  yAxisId="amount"
                  type="monotone"
                  dataKey="totalAmount"
                  stroke="#52c41a"
                  fill="#52c41a"
                  fillOpacity={0.3}
                  strokeWidth={2}
                  name="总金额"
                  dot={{ r: 4 }}
                  activeDot={{ r: 6 }}
                />

                {/* 已支付金额 */}
                <DataComponent
                  yAxisId="amount"
                  type="monotone"
                  dataKey="paidAmount"
                  stroke="#faad14"
                  fill="#faad14"
                  fillOpacity={0.3}
                  strokeWidth={2}
                  name="已支付金额"
                  dot={{ r: 4 }}
                  activeDot={{ r: 6 }}
                />

                {/* 对比总金额 */}
                {showComparison && comparisonData.length > 0 && (
                  <DataComponent
                    yAxisId="amount"
                    type="monotone"
                    dataKey="comparisonTotalAmount"
                    stroke="#ff9c6e"
                    fill="#ff9c6e"
                    fillOpacity={0.1}
                    strokeWidth={2}
                    strokeDasharray="5 5"
                    name="上期总金额"
                    dot={{ r: 3 }}
                  />
                )}
              </ChartComponent>
            </ResponsiveContainer>

            {/* 图表说明 */}
            <div className="sales-trend-chart-legend">
              <Space split={<span>|</span>}>
                <span>订单数: {trendData.reduce((sum, item) => sum + item.orderCount, 0)}</span>
                <span>总金额: {formatCurrency(trendData.reduce((sum, item) => sum + item.totalAmount, 0))}</span>
                <span>已支付: {formatCurrency(trendData.reduce((sum, item) => sum + item.paidAmount, 0))}</span>
              </Space>
            </div>
          </div>
        )}
      </Card>
    </div>
  );
};

export default SalesTrendChart;