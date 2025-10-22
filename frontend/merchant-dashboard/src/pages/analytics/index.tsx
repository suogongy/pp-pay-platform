/**
 * 数据分析页面
 * 商户数据分析和报表的主页面
 */

import React, { useState, useEffect } from 'react';
import { Layout, Row, Col, Card, Tabs, Alert, Button, Space } from 'antd';
import {
  BarChartOutlined,
  LineChartOutlined,
  PieChartOutlined,
  DownloadOutlined,
  FileTextOutlined,
  SettingOutlined
} from '@ant-design/icons';
import { useRouter } from 'next/router';

import DashboardOverview from '@/components/analytics/DashboardOverview';
import SalesTrendChart from '@/components/charts/SalesTrendChart';
import HotProductsChart from '@/components/analytics/HotProductsChart';
import PaymentMethodChart from '@/components/analytics/PaymentMethodChart';
import CustomerAnalyticsCard from '@/components/analytics/CustomerAnalyticsCard';
import RevenueAnalysisCard from '@/components/analytics/RevenueAnalysisCard';
import ExportModal from '@/components/analytics/ExportModal';

import './index.css';

const { Content } = Layout;
const { TabPane } = Tabs;

interface AnalyticsPageProps {
  merchantId: number;
}

const AnalyticsPage: React.FC<AnalyticsPageProps> = ({ merchantId }) => {
  const router = useRouter();
  const [activeTab, setActiveTab] = useState('overview');
  const [dateRange, setDateRange] = useState<[string, string]>([
    new Date(Date.now() - 30 * 24 * 60 * 60 * 1000).toISOString().split('T')[0],
    new Date().toISOString().split('T')[0]
  ]);
  const [exportModalVisible, setExportModalVisible] = useState(false);

  // 处理标签页切换
  const handleTabChange = (key: string) => {
    setActiveTab(key);
    // 更新URL以反映当前标签页
    router.push({
      pathname: router.pathname,
      query: { ...router.query, tab: key }
    }, undefined, { shallow: true });
  };

  // 处理日期范围变化
  const handleDateRangeChange = (dates: [string, string]) => {
    setDateRange(dates);
    // 更新URL以反映日期范围
    router.push({
      pathname: router.pathname,
      query: { ...router.query, startDate: dates[0], endDate: dates[1] }
    }, undefined, { shallow: true });
  };

  // 打开导出模态框
  const handleOpenExportModal = () => {
    setExportModalVisible(true);
  };

  // 关闭导出模态框
  const handleCloseExportModal = () => {
    setExportModalVisible(false);
  };

  // 从URL查询参数中恢复状态
  useEffect(() => {
    const { tab, startDate, endDate } = router.query;

    if (tab && typeof tab === 'string') {
      setActiveTab(tab);
    }

    if (startDate && endDate && typeof startDate === 'string' && typeof endDate === 'string') {
      setDateRange([startDate, endDate]);
    }
  }, [router.query]);

  return (
    <div className="analytics-page">
      <Content className="analytics-page-content">
        {/* 页面头部 */}
        <div className="analytics-page-header">
          <div className="analytics-page-title">
            <h1>数据分析</h1>
            <p>深入了解您的业务表现，做出数据驱动的决策</p>
          </div>

          <div className="analytics-page-actions">
            <Space>
              <Button
                icon={<DownloadOutlined />}
                onClick={handleOpenExportModal}
              >
                导出报表
              </Button>
              <Button
                icon={<SettingOutlined />}
                onClick={() => router.push('/analytics/settings')}
              >
                分析设置
              </Button>
            </Space>
          </div>
        </div>

        {/* 主要内容区域 */}
        <div className="analytics-page-main">
          <Tabs
            activeKey={activeTab}
            onChange={handleTabChange}
            className="analytics-tabs"
            size="large"
          >
            {/* 概览标签页 */}
            <TabPane
              tab={
                <span>
                  <BarChartOutlined />
                  业务概览
                </span>
              }
              key="overview"
            >
              <div className="analytics-tab-content">
                <DashboardOverview
                  merchantId={merchantId}
                  onDateRangeChange={handleDateRangeChange}
                />
              </div>
            </TabPane>

            {/* 销售分析标签页 */}
            <TabPane
              tab={
                <span>
                  <LineChartOutlined />
                  销售分析
                </span>
              }
              key="sales"
            >
              <div className="analytics-tab-content">
                <Row gutter={[24, 24]}>
                  <Col span={24}>
                    <SalesTrendChart
                      merchantId={merchantId}
                      dateRange={dateRange}
                      height={500}
                      showComparison={true}
                    />
                  </Col>

                  <Col xs={24} lg={12}>
                    <HotProductsChart
                      merchantId={merchantId}
                      dateRange={dateRange}
                      height={400}
                    />
                  </Col>

                  <Col xs={24} lg={12}>
                    <RevenueAnalysisCard
                      merchantId={merchantId}
                      dateRange={dateRange}
                    />
                  </Col>
                </Row>
              </div>
            </TabPane>

            {/* 客户分析标签页 */}
            <TabPane
              tab={
                <span>
                  <PieChartOutlined />
                  客户分析
                </span>
              }
              key="customers"
            >
              <div className="analytics-tab-content">
                <Row gutter={[24, 24]}>
                  <Col xs={24} lg={12}>
                    <CustomerAnalyticsCard
                      merchantId={merchantId}
                      dateRange={dateRange}
                    />
                  </Col>

                  <Col xs={24} lg={12}>
                    <PaymentMethodChart
                      merchantId={merchantId}
                      dateRange={dateRange}
                      height={400}
                    />
                  </Col>
                </Row>
              </div>
            </TabPane>

            {/* 产品分析标签页 */}
            <TabPane
              tab={
                <span>
                  <FileTextOutlined />
                  产品分析
                </span>
              }
              key="products"
            >
              <div className="analytics-tab-content">
                <Alert
                  message="功能开发中"
                  description="产品分析功能正在开发中，敬请期待。"
                  type="info"
                  showIcon
                  style={{ marginBottom: 24 }}
                />

                <Card title="产品性能分析" loading={true}>
                  <div style={{ height: 400 }}></div>
                </Card>
              </div>
            </TabPane>

            {/* 财务分析标签页 */}
            <TabPane
              tab={
                <span>
                  <FileTextOutlined />
                  财务分析
                </span>
              }
              key="finance"
            >
              <div className="analytics-tab-content">
                <Alert
                  message="功能开发中"
                  description="财务分析功能正在开发中，敬请期待。"
                  type="info"
                  showIcon
                  style={{ marginBottom: 24 }}
                />

                <Row gutter={[24, 24]}>
                  <Col span={24}>
                    <Card title="财务健康度" loading={true}>
                      <div style={{ height: 400 }}></div>
                    </Card>
                  </Col>
                </Row>
              </div>
            </TabPane>
          </Tabs>
        </div>

        {/* 导出模态框 */}
        <ExportModal
          visible={exportModalVisible}
          onCancel={handleCloseExportModal}
          merchantId={merchantId}
          dateRange={dateRange}
          activeTab={activeTab}
        />
      </Content>
    </div>
  );
};

// 页面包装器，处理商户ID获取
const AnalyticsPageWrapper: React.FC = () => {
  // 这里可以从上下文、路由或状态管理中获取商户ID
  // 暂时使用固定的商户ID，实际应用中应该从认证信息中获取
  const merchantId = 1; // 应该从用户上下文或路由参数中获取

  return <AnalyticsPage merchantId={merchantId} />;
};

export default AnalyticsPageWrapper;