'use client';

import React, { useState } from 'react';
import PaymentHistory from '@/components/payment/PaymentHistory';
import { useRouter } from 'next/router';

export default function PaymentHistoryPage() {
  const router = useRouter();
  const [view, setView] = useState<'list' | 'statistics'>('list');

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <div className="container mx-auto px-4">
        {/* 页面标题 */}
        <div className="flex justify-between items-center mb-8">
          <div>
            <h1 className="text-3xl font-bold text-gray-900">支付历史</h1>
            <p className="text-gray-600 mt-2">查看您的所有支付记录</p>
          </div>
          <div className="flex space-x-3">
            <button
              onClick={() => router.push('/payment')}
              className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
            >
              新建支付
            </button>
            <button
              onClick={() => router.push('/orders')}
              className="px-4 py-2 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
            >
              订单管理
            </button>
          </div>
        </div>

        {/* 视图切换 */}
        <div className="mb-6">
          <div className="border-b border-gray-200">
            <nav className="-mb-px flex space-x-8">
              <button
                onClick={() => setView('list')}
                className={`py-2 px-1 border-b-2 font-medium text-sm ${
                  view === 'list'
                    ? 'border-blue-500 text-blue-600'
                    : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
                }`}
              >
                支付记录
              </button>
              <button
                onClick={() => setView('statistics')}
                className={`py-2 px-1 border-b-2 font-medium text-sm ${
                  view === 'statistics'
                    ? 'border-blue-500 text-blue-600'
                    : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
                }`}
              >
                统计分析
              </button>
            </nav>
          </div>
        </div>

        {/* 内容区域 */}
        <div>
          {view === 'list' ? (
            <PaymentHistory limit={20} showLoadMore={true} />
          ) : (
            <PaymentStatistics />
          )}
        </div>
      </div>
    </div>
  );
}

// 支付统计组件
function PaymentStatistics() {
  const [statistics, setStatistics] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  React.useEffect(() => {
    fetchStatistics();
  }, []);

  const fetchStatistics = async () => {
    try {
      setLoading(true);
      const response = await fetch('/api/payment/statistics');
      const result = await response.json();

      if (result.success) {
        setStatistics(result.data);
      } else {
        setError(result.message || '获取统计数据失败');
      }
    } catch (error) {
      console.error('Fetch statistics error:', error);
      setError('网络错误，请稍后重试');
    } finally {
      setLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mr-3"></div>
        <span className="text-gray-600">加载统计数据中...</span>
      </div>
    );
  }

  if (error) {
    return (
      <div className="text-center py-12">
        <div className="text-red-600 text-4xl mb-4">⚠️</div>
        <p className="text-gray-600 mb-4">{error}</p>
        <button
          onClick={fetchStatistics}
          className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
        >
          重试
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* 统计卡片 */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        <StatCard
          title="总支付次数"
          value={statistics?.totalPayments || 0}
          icon="💳"
          color="blue"
        />
        <StatCard
          title="成功支付次数"
          value={statistics?.successfulPayments || 0}
          icon="✅"
          color="green"
        />
        <StatCard
          title="失败支付次数"
          value={statistics?.failedPayments || 0}
          icon="❌"
          color="red"
        />
        <StatCard
          title="总支付金额"
          value={`¥${(statistics?.totalAmount || 0).toFixed(2)}`}
          icon="💰"
          color="yellow"
        />
      </div>

      {/* 支付方式统计 */}
      <div className="bg-white rounded-lg shadow p-6">
        <h3 className="text-lg font-medium text-gray-900 mb-4">支付方式统计</h3>
        <div className="space-y-3">
          {statistics?.paymentMethods?.map((method: any) => (
            <div key={method.method} className="flex items-center justify-between">
              <div className="flex items-center">
                <div className="w-8 h-8 bg-gray-100 rounded-full flex items-center justify-center mr-3">
                  {getMethodIcon(method.method)}
                </div>
                <div>
                  <div className="font-medium text-gray-900">
                    {getMethodText(method.method)}
                  </div>
                  <div className="text-sm text-gray-500">
                    {method.count} 次支付
                  </div>
                </div>
              </div>
              <div className="text-right">
                <div className="font-semibold text-gray-900">
                  ¥{method.amount.toFixed(2)}
                </div>
                <div className="text-sm text-gray-500">
                  {((method.count / statistics.totalPayments) * 100).toFixed(1)}%
                </div>
              </div>
            </div>
          )) || (
            <div className="text-center text-gray-500 py-8">
              暂无统计数据
            </div>
          )}
        </div>
      </div>

      {/* 最近支付趋势 */}
      <div className="bg-white rounded-lg shadow p-6">
        <h3 className="text-lg font-medium text-gray-900 mb-4">最近7天支付趋势</h3>
        <div className="h-64 flex items-center justify-center bg-gray-50 rounded">
          <p className="text-gray-500">图表功能开发中...</p>
        </div>
      </div>
    </div>
  );
}

// 统计卡片组件
function StatCard({ title, value, icon, color }: {
  title: string;
  value: string | number;
  icon: string;
  color: 'blue' | 'green' | 'red' | 'yellow';
}) {
  const colorClasses = {
    blue: 'bg-blue-50 text-blue-600',
    green: 'bg-green-50 text-green-600',
    red: 'bg-red-50 text-red-600',
    yellow: 'bg-yellow-50 text-yellow-600'
  };

  return (
    <div className="bg-white rounded-lg shadow p-6">
      <div className="flex items-center">
        <div className={`p-3 rounded-full ${colorClasses[color]}`}>
          <span className="text-2xl">{icon}</span>
        </div>
        <div className="ml-4">
          <p className="text-sm font-medium text-gray-600">{title}</p>
          <p className="text-2xl font-bold text-gray-900">{value}</p>
        </div>
      </div>
    </div>
  );
}

// 获取支付方式图标
function getMethodIcon(method: string): string {
  const icons: { [key: string]: string } = {
    'alipay': '💰',
    'wechat': '💚',
    'bankcard': '💳',
    'unionpay': '🔵',
    'applepay': '🍎'
  };
  return icons[method] || '💳';
}

// 获取支付方式文本
function getMethodText(method: string): string {
  const texts: { [key: string]: string } = {
    'alipay': '支付宝',
    'wechat': '微信支付',
    'bankcard': '银行卡',
    'unionpay': '银联',
    'applepay': 'Apple Pay'
  };
  return texts[method] || method;
}