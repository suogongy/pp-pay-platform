'use client';

import React, { useState, useEffect } from 'react';
import { PaymentRecord, PaymentStatus } from '@/types/payment';

interface PaymentHistoryProps {
  customerId?: string;
  merchantId?: string;
  limit?: number;
  showLoadMore?: boolean;
}

export default function PaymentHistory({
  customerId,
  merchantId,
  limit = 10,
  showLoadMore = true
}: PaymentHistoryProps) {
  const [payments, setPayments] = useState<PaymentRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [hasMore, setHasMore] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);
  const [filter, setFilter] = useState({
    status: 'all',
    dateRange: '7days', // 7days, 30days, 90days, all
    paymentMethod: 'all'
  });

  // 获取支付历史
  const fetchPaymentHistory = async (page: number = 1, append: boolean = false) => {
    try {
      setLoading(true);
      setError(null);

      const params = new URLSearchParams({
        page: page.toString(),
        size: limit.toString(),
        ...(customerId && { customerId }),
        ...(merchantId && { merchantId }),
        ...(filter.status !== 'all' && { status: filter.status }),
        ...(filter.paymentMethod !== 'all' && { paymentMethod: filter.paymentMethod })
      });

      // 添加时间范围
      const now = new Date();
      let startDate: Date | null = null;
      switch (filter.dateRange) {
        case '7days':
          startDate = new Date(now.getTime() - 7 * 24 * 60 * 60 * 1000);
          break;
        case '30days':
          startDate = new Date(now.getTime() - 30 * 24 * 60 * 60 * 1000);
          break;
        case '90days':
          startDate = new Date(now.getTime() - 90 * 24 * 60 * 60 * 1000);
          break;
        default:
          break;
      }
      if (startDate) {
        params.append('startDate', startDate.toISOString());
        params.append('endDate', now.toISOString());
      }

      const response = await fetch(`/api/payment/history?${params}`);
      const result = await response.json();

      if (result.success) {
        const newPayments = result.data.records || [];
        if (append) {
          setPayments(prev => [...prev, ...newPayments]);
        } else {
          setPayments(newPayments);
        }
        setHasMore(result.data.hasMore || false);
        setCurrentPage(page);
      } else {
        setError(result.message || '获取支付历史失败');
      }
    } catch (error) {
      console.error('Fetch payment history error:', error);
      setError('网络错误，请稍后重试');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPaymentHistory();
  }, [filter]);

  // 加载更多
  const handleLoadMore = () => {
    if (!loading && hasMore) {
      fetchPaymentHistory(currentPage + 1, true);
    }
  };

  // 刷新
  const handleRefresh = () => {
    setPayments([]);
    setCurrentPage(1);
    fetchPaymentHistory(1, false);
  };

  // 获取状态样式
  const getStatusStyle = (status: PaymentStatus) => {
    switch (status) {
      case 'COMPLETED':
        return 'bg-green-100 text-green-800';
      case 'FAILED':
        return 'bg-red-100 text-red-800';
      case 'CANCELLED':
        return 'bg-gray-100 text-gray-800';
      case 'EXPIRED':
        return 'bg-orange-100 text-orange-800';
      case 'PROCESSING':
        return 'bg-blue-100 text-blue-800';
      default:
        return 'bg-yellow-100 text-yellow-800';
    }
  };

  // 获取状态文本
  const getStatusText = (status: PaymentStatus) => {
    switch (status) {
      case 'COMPLETED':
        return '支付成功';
      case 'FAILED':
        return '支付失败';
      case 'CANCELLED':
        return '已取消';
      case 'EXPIRED':
        return '已过期';
      case 'PROCESSING':
        return '处理中';
      default:
        return '待支付';
    }
  };

  // 获取支付方式文本
  const getPaymentMethodText = (method: string) => {
    const methodMap: { [key: string]: string } = {
      'alipay': '支付宝',
      'wechat': '微信支付',
      'bankcard': '银行卡',
      'unionpay': '银联',
      'applepay': 'Apple Pay'
    };
    return methodMap[method] || method;
  };

  if (loading && payments.length === 0) {
    return (
      <div className="flex items-center justify-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600 mr-3"></div>
        <span className="text-gray-600">加载中...</span>
      </div>
    );
  }

  if (error) {
    return (
      <div className="text-center py-12">
        <div className="text-red-600 text-4xl mb-4">⚠️</div>
        <p className="text-gray-600 mb-4">{error}</p>
        <button
          onClick={handleRefresh}
          className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
        >
          重试
        </button>
      </div>
    );
  }

  if (payments.length === 0 && !loading) {
    return (
      <div className="text-center py-12">
        <div className="text-gray-400 text-4xl mb-4">📝</div>
        <p className="text-gray-600">暂无支付记录</p>
      </div>
    );
  }

  return (
    <div className="bg-white rounded-lg shadow">
      {/* 筛选器 */}
      <div className="border-b border-gray-200 p-4">
        <div className="flex flex-wrap gap-4 items-center">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              状态筛选
            </label>
            <select
              value={filter.status}
              onChange={(e) => setFilter(prev => ({ ...prev, status: e.target.value }))}
              className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="all">全部状态</option>
              <option value="COMPLETED">支付成功</option>
              <option value="FAILED">支付失败</option>
              <option value="CANCELLED">已取消</option>
              <option value="EXPIRED">已过期</option>
            </select>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              时间范围
            </label>
            <select
              value={filter.dateRange}
              onChange={(e) => setFilter(prev => ({ ...prev, dateRange: e.target.value }))}
              className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="7days">最近7天</option>
              <option value="30days">最近30天</option>
              <option value="90days">最近90天</option>
              <option value="all">全部时间</option>
            </select>
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              支付方式
            </label>
            <select
              value={filter.paymentMethod}
              onChange={(e) => setFilter(prev => ({ ...prev, paymentMethod: e.target.value }))}
              className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="all">全部方式</option>
              <option value="alipay">支付宝</option>
              <option value="wechat">微信支付</option>
              <option value="bankcard">银行卡</option>
              <option value="unionpay">银联</option>
            </select>
          </div>

          <div className="flex items-end">
            <button
              onClick={handleRefresh}
              disabled={loading}
              className="px-4 py-2 bg-gray-100 text-gray-700 rounded-md hover:bg-gray-200 disabled:opacity-50 transition-colors"
            >
              刷新
            </button>
          </div>
        </div>
      </div>

      {/* 支付列表 */}
      <div className="divide-y divide-gray-200">
        {payments.map((payment) => (
          <div key={payment.transactionId} className="p-4 hover:bg-gray-50 transition-colors">
            <div className="flex items-center justify-between">
              <div className="flex-1">
                <div className="flex items-center space-x-3">
                  <div className="font-medium text-gray-900">
                    {payment.orderId || payment.subject || '支付订单'}
                  </div>
                  <span className={`px-2 py-1 text-xs font-medium rounded-full ${getStatusStyle(payment.status)}`}>
                    {getStatusText(payment.status)}
                  </span>
                </div>

                <div className="mt-1 text-sm text-gray-500">
                  <span className="mr-4">
                    单号：{payment.transactionId.slice(-8)}
                  </span>
                  <span className="mr-4">
                    方式：{getPaymentMethodText(payment.paymentMethod)}
                  </span>
                  <span>
                    时间：{new Date(payment.createdAt).toLocaleString()}
                  </span>
                </div>

                {payment.failureReason && (
                  <div className="mt-1 text-sm text-red-600">
                    失败原因：{payment.failureReason}
                  </div>
                )}
              </div>

              <div className="text-right">
                <div className="text-lg font-semibold text-gray-900">
                  ¥{payment.amount.toFixed(2)}
                </div>
                <div className="text-sm text-gray-500">
                  {payment.currency}
                </div>
              </div>
            </div>

            {/* 操作按钮 */}
            <div className="mt-3 flex space-x-2">
              <button
                onClick={() => window.open(`/payment/${payment.transactionId}`, '_blank')}
                className="text-sm text-blue-600 hover:text-blue-800 transition-colors"
              >
                查看详情
              </button>
              {payment.status === 'FAILED' && payment.canRetry && (
                <button
                  onClick={() => window.location.href = `/payment?orderId=${payment.orderId}`}
                  className="text-sm text-blue-600 hover:text-blue-800 transition-colors"
                >
                  重新支付
                </button>
              )}
              {payment.status === 'COMPLETED' && (
                <button
                  onClick={() => window.open(`/receipt/${payment.transactionId}`, '_blank')}
                  className="text-sm text-blue-600 hover:text-blue-800 transition-colors"
                >
                  查看凭证
                </button>
              )}
            </div>
          </div>
        ))}
      </div>

      {/* 加载更多 */}
      {showLoadMore && hasMore && (
        <div className="p-4 text-center">
          <button
            onClick={handleLoadMore}
            disabled={loading}
            className="px-6 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 disabled:opacity-50 transition-colors"
          >
            {loading ? '加载中...' : '加载更多'}
          </button>
        </div>
      )}

      {payments.length > 0 && !hasMore && (
        <div className="p-4 text-center text-gray-500 text-sm">
          已显示全部支付记录
        </div>
      )}
    </div>
  );
}