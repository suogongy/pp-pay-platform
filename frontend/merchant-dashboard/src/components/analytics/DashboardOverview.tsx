/**
 * 仪表板概览组件
 * 显示商户业务的核心指标概览
 */

import React, { useState, useEffect } from 'react';
import {
  Card,
  Row,
  Col,
  Statistic,
  Spin,
  Alert,
  Space,
  Typography,
  Button,
  DatePicker,
  Select,
  Tooltip,
  Badge
} from 'antd';
import {
  ShoppingCartOutlined,
  DollarCircleOutlined,
  UserOutlined,
  TrendingUpOutlined,
  ReloadOutlined,
  InfoCircleOutlined,
  WarningOutlined
} from '@ant-design/icons';
import dayjs from 'dayjs';

import analyticsService from '@/services/analyticsService';
import { BusinessDashboard, AnalyticsCard } from '@/types/analytics';
import './DashboardOverview.css';

const { Title, Text } = Typography;
const { RangePicker } = DatePicker;
const { Option } = Select;

interface DashboardOverviewProps {
  merchantId: number;
  onDateRangeChange?: (dates: [string, string]) => void;
}

const DashboardOverview: React.FC<DashboardOverviewProps> = ({
  merchantId,
  onDateRangeChange
}) => {
  const [loading, setLoading] = useState(true);
  const [dashboardData, setDashboardData] = useState<BusinessDashboard | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [dateRange, setDateRange] = useState<[string, string]>([
    dayjs().subtract(30, 'day').format('YYYY-MM-DD'),
    dayjs().format('YYYY-MM-DD')
  ]);
  const [refreshing, setRefreshing] = useState(false);

  // 加载仪表板数据
  const loadDashboardData = async () => {
    try {
      setLoading(true);
      setError(null);

      const response = await analyticsService.getBusinessDashboard({
        merchantId,
        startDate: dateRange[0],
        endDate: dateRange[1]
      });

      if (response.success && response.data) {
        setDashboardData(response.data);
      } else {
        setError(response.message || '加载仪表板数据失败');
      }
    } catch (err: any) {
      console.error('Failed to load dashboard data:', err);
      setError(err.message || '网络错误，请稍后重试');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  // 刷新数据
  const handleRefresh = async () => {
    setRefreshing(true);
    await loadDashboardData();
  };

  // 日期范围变化处理
  const handleDateRangeChange = (dates: any) => {
    if (dates && dates.length === 2) {
      const newRange: [string, string] = [
        dates[0].format('YYYY-MM-DD'),
        dates[1].format('YYYY-MM-DD')
      ];
      setDateRange(newRange);
      onDateRangeChange?.(newRange);
    }
  };

  // 格式化金额
  const formatCurrency = (amount: number) => {
    return new Intl.NumberFormat('zh-CN', {
      style: 'currency',
      currency: 'CNY',
      minimumFractionDigits: 2
    }).format(amount);
  };

  // 格式化百分比
  const formatPercentage = (value: number) => {
    return `${value.toFixed(2)}%`;
  };

  // 获取变化颜色
  const getChangeColor = (change: number) => {
    if (change > 0) return '#52c41a';
    if (change < 0) return '#ff4d4f';
    return '#8c8c8c';
  };

  // 获取变化图标
  const getChangeIcon = (change: number) => {
    if (change > 0) return <TrendingUpOutlined style={{ color: '#52c41a' }} />;
    if (change < 0) return <TrendingUpOutlined style={{ color: '#ff4d4f', transform: 'rotate(180deg)' }} />;
    return <TrendingUpOutlined style={{ color: '#8c8c8c' }} />;
  };

  useEffect(() => {
    loadDashboardData();
  }, [merchantId, dateRange]);

  if (loading) {
    return (
      <div className="dashboard-overview-loading">
        <Spin size="large" tip="加载仪表板数据中..." />
      </div>
    );
  }

  if (error) {
    return (
      <div className="dashboard-overview-error">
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
    );
  }

  if (!dashboardData) {
    return (
      <div className="dashboard-overview-empty">
        <Alert
          message="暂无数据"
          description="当前时间范围内没有业务数据"
          type="info"
          showIcon
        />
      </div>
    );
  }

  const { transactionOverview, customerAnalytics, revenueAnalysis, alerts } = dashboardData;

  return (
    <div className="dashboard-overview">
      {/* 头部工具栏 */}
      <div className="dashboard-overview-header">
        <div className="dashboard-overview-title">
          <Title level={3}>业务概览</Title>
          <Space>
            <Tooltip title="数据更新时间">
              <Text type="secondary">
                {dayjs().format('YYYY-MM-DD HH:mm:ss')}
              </Text>
            </Tooltip>
            {alerts && alerts.length > 0 && (
              <Badge count={alerts.length}>
                <WarningOutlined style={{ color: '#faad14', fontSize: 18 }} />
              </Badge>
            )}
          </Space>
        </div>

        <div className="dashboard-overview-controls">
          <Space>
            <RangePicker
              value={[dayjs(dateRange[0]), dayjs(dateRange[1])]}
              onChange={handleDateRangeChange}
              format="YYYY-MM-DD"
              allowClear={false}
            />
            <Tooltip title="刷新数据">
              <Button
                icon={<ReloadOutlined />}
                onClick={handleRefresh}
                loading={refreshing}
              />
            </Tooltip>
          </Space>
        </div>
      </div>

      {/* 警报信息 */}
      {alerts && alerts.length > 0 && (
        <div className="dashboard-overview-alerts">
          <Alert
            message="业务警报"
            description={
              <div>
                {alerts.slice(0, 3).map((alert, index) => (
                  <div key={index}>
                    <Badge status={alert.type as any} />
                    <Text style={{ marginLeft: 8 }}>{alert.message}</Text>
                  </div>
                ))}
                {alerts.length > 3 && (
                  <Text type="secondary">
                    还有 {alerts.length - 3} 条警报...
                  </Text>
                )}
              </div>
            }
            type="warning"
            showIcon
            closable
          />
        </div>
      )}

      {/* 核心指标卡片 */}
      <Row gutter={[16, 16]} className="dashboard-overview-cards">
        {/* 订单统计 */}
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic
              title="总订单数"
              value={transactionOverview.totalOrders}
              prefix={<ShoppingCartOutlined />}
              valueStyle={{ color: '#1890ff' }}
              suffix={
                <div className="statistic-suffix">
                  <div className="change-indicator">
                    {getChangeIcon(0)}
                    <Text style={{ color: getChangeColor(0), fontSize: 12 }}>
                      0%
                    </Text>
                  </div>
                </div>
              }
            />
            <div className="statistic-details">
              <Space split={<span>|</span>}>
                <Text type="secondary">已付: {transactionOverview.paidOrders}</Text>
                <Text type="secondary">待付: {transactionOverview.pendingOrders}</Text>
              </Space>
            </div>
          </Card>
        </Col>

        {/* 收入统计 */}
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic
              title="总收入"
              value={revenueAnalysis.totalRevenue}
              prefix={<DollarCircleOutlined />}
              formatter={formatCurrency}
              valueStyle={{ color: '#52c41a' }}
              suffix={
                <div className="statistic-suffix">
                  <div className="change-indicator">
                    {getChangeIcon(0)}
                    <Text style={{ color: getChangeColor(0), fontSize: 12 }}>
                      0%
                    </Text>
                  </div>
                </div>
              }
            />
            <div className="statistic-details">
              <Space split={<span>|</span>}>
                <Text type="secondary">净收入: {formatCurrency(revenueAnalysis.netRevenue)}</Text>
                <Text type="secondary">日均: {formatCurrency(revenueAnalysis.dailyAverageRevenue)}</Text>
              </Space>
            </div>
          </Card>
        </Col>

        {/* 客户统计 */}
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic
              title="总客户数"
              value={customerAnalytics.totalCustomers}
              prefix={<UserOutlined />}
              valueStyle={{ color: '#722ed1' }}
              suffix={
                <div className="statistic-suffix">
                  <div className="change-indicator">
                    {getChangeIcon(0)}
                    <Text style={{ color: getChangeColor(0), fontSize: 12 }}>
                      0%
                    </Text>
                  </div>
                </div>
              }
            />
            <div className="statistic-details">
              <Space split={<span>|</span>}>
                <Text type="secondary">新客: {customerAnalytics.newCustomers}</Text>
                <Text type="secondary">留存率: {formatPercentage(customerAnalytics.retentionRate)}</Text>
              </Space>
            </div>
          </Card>
        </Col>

        {/* 成功率 */}
        <Col xs={24} sm={12} lg={6}>
          <Card>
            <Statistic
              title="支付成功率"
              value={transactionOverview.successRate}
              precision={2}
              suffix="%"
              prefix={<TrendingUpOutlined />}
              valueStyle={{
                color: transactionOverview.successRate >= 95 ? '#52c41a' :
                       transactionOverview.successRate >= 90 ? '#faad14' : '#ff4d4f'
              }}
              suffix={
                <div className="statistic-suffix">
                  <Tooltip title="目标: 95%">
                    <InfoCircleOutlined style={{ color: '#8c8c8c', marginLeft: 8 }} />
                  </Tooltip>
                </div>
              }
            />
            <div className="statistic-details">
              <Space split={<span>|</span>}>
                <Text type="secondary">平均客单价: {formatCurrency(transactionOverview.averageOrderAmount)}</Text>
              </Space>
            </div>
          </Card>
        </Col>
      </Row>

      {/* 快速操作 */}
      <Card title="快速操作" className="dashboard-overview-actions">
        <Row gutter={[16, 16]}>
          <Col xs={24} sm={8} md={6}>
            <Button block size="large" icon={<ShoppingCartOutlined />}>
              查看订单
            </Button>
          </Col>
          <Col xs={24} sm={8} md={6}>
            <Button block size="large" icon={<UserOutlined />}>
              客户管理
            </Button>
          </Col>
          <Col xs={24} sm={8} md={6}>
            <Button block size="large" icon={<DollarCircleOutlined />}>
              财务报表
            </Button>
          </Col>
          <Col xs={24} sm={8} md={6}>
            <Button block size="large" icon={<TrendingUpOutlined />}>
              数据分析
            </Button>
          </Col>
        </Row>
      </Card>
    </div>
  );
};

export default DashboardOverview;