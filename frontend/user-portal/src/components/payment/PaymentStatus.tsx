'use client';

import React, { useState, useEffect } from 'react';
import { PaymentStatus as PaymentStatusType } from '@/types/payment';

interface PaymentStatusProps {
  paymentId: string;
  orderId?: string;
  onStatusChange?: (status: PaymentStatusType) => void;
  onComplete?: () => void;
  onCancel?: () => void;
}

export default function PaymentStatus({
  paymentId,
  orderId,
  onStatusChange,
  onComplete,
  onCancel
}: PaymentStatusProps) {
  const [status, setStatus] = useState<PaymentStatusType>('PENDING');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [paymentInfo, setPaymentInfo] = useState<any>(null);

  // 定期检查支付状态
  useEffect(() => {
    const checkPaymentStatus = async () => {
      try {
        const response = await fetch(`/api/payment/status/${paymentId}`);
        const result = await response.json();

        if (result.success) {
          const newStatus = result.data.status;
          setStatus(newStatus);
          setPaymentInfo(result.data);
          setError(null);

          // 通知状态变化
          onStatusChange?.(newStatus);

          // 如果支付完成或失败，停止轮询
          if (newStatus === 'COMPLETED' || newStatus === 'FAILED' || newStatus === 'CANCELLED') {
            setLoading(false);
            if (newStatus === 'COMPLETED') {
              onComplete?.();
            } else if (newStatus === 'CANCELLED') {
              onCancel?.();
            }
          }
        } else {
          setError(result.message || '查询支付状态失败');
        }
      } catch (error) {
        console.error('Check payment status error:', error);
        setError('网络错误，无法查询支付状态');
      }
    };

    // 立即检查一次
    checkPaymentStatus();

    // 定期检查状态（仅在进行中的支付）
    const interval = setInterval(() => {
      if (status === 'PENDING' || status === 'PROCESSING') {
        checkPaymentStatus();
      }
    }, 3000); // 每3秒检查一次

    return () => clearInterval(interval);
  }, [paymentId, status, onStatusChange, onComplete, onCancel]);

  // 获取状态显示信息
  const getStatusInfo = () => {
    switch (status) {
      case 'PENDING':
        return {
          color: 'text-yellow-600',
          bgColor: 'bg-yellow-100',
          icon: '⏳',
          title: '等待支付',
          description: '请选择支付方式完成支付'
        };
      case 'PROCESSING':
        return {
          color: 'text-blue-600',
          bgColor: 'bg-blue-100',
          icon: '⚡',
          title: '支付处理中',
          description: '正在处理您的支付请求，请稍候...'
        };
      case 'COMPLETED':
        return {
          color: 'text-green-600',
          bgColor: 'bg-green-100',
          icon: '✅',
          title: '支付成功',
          description: '您的支付已完成，感谢您的购买'
        };
      case 'FAILED':
        return {
          color: 'text-red-600',
          bgColor: 'bg-red-100',
          icon: '❌',
          title: '支付失败',
          description: paymentInfo?.failureReason || '支付过程中出现错误，请重试'
        };
      case 'CANCELLED':
        return {
          color: 'text-gray-600',
          bgColor: 'bg-gray-100',
          icon: '🚫',
          title: '支付已取消',
          description: '您已取消本次支付'
        };
      case 'EXPIRED':
        return {
          color: 'text-orange-600',
          bgColor: 'bg-orange-100',
          icon: '⏰',
          title: '支付已过期',
          description: '支付已超过有效时间，请重新发起支付'
        };
      default:
        return {
          color: 'text-gray-600',
          bgColor: 'bg-gray-100',
          icon: '❓',
          title: '未知状态',
          description: '支付状态异常，请联系客服'
        };
    }
  };

  const statusInfo = getStatusInfo();

  // 重新支付
  const handleRetryPayment = () => {
    if (orderId) {
      window.location.href = `/payment?orderId=${orderId}`;
    } else {
      window.location.href = '/';
    }
  };

  // 查看订单详情
  const handleViewOrder = () => {
    if (orderId) {
      window.location.href = `/orders/${orderId}`;
    }
  };

  // 返回首页
  const handleGoHome = () => {
    window.location.href = '/';
  };

  if (loading && !paymentInfo) {
    return (
      <div className="flex items-center justify-center min-h-[400px]">
        <div className="text-center">
          <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600 mx-auto mb-4"></div>
          <p className="text-gray-600">正在查询支付状态...</p>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="max-w-2xl mx-auto bg-white rounded-lg shadow-lg p-6">
        <div className="text-center">
          <div className="text-red-600 text-4xl mb-4">⚠️</div>
          <h2 className="text-xl font-semibold text-gray-900 mb-2">查询失败</h2>
          <p className="text-gray-600 mb-6">{error}</p>
          <div className="flex space-x-4 justify-center">
            <button
              onClick={() => window.location.reload()}
              className="px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
            >
              重试
            </button>
            <button
              onClick={handleGoHome}
              className="px-4 py-2 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
            >
              返回首页
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-2xl mx-auto bg-white rounded-lg shadow-lg p-6">
      {/* 状态显示 */}
      <div className={`${statusInfo.bgColor} rounded-lg p-6 mb-6`}>
        <div className="flex items-center">
          <div className="text-4xl mr-4">{statusInfo.icon}</div>
          <div>
            <h2 className={`text-xl font-semibold ${statusInfo.color}`}>
              {statusInfo.title}
            </h2>
            <p className="text-gray-600 mt-1">{statusInfo.description}</p>
          </div>
        </div>
      </div>

      {/* 支付信息 */}
      {paymentInfo && (
        <div className="border-t border-gray-200 pt-6 mb-6">
          <h3 className="text-lg font-medium text-gray-900 mb-4">支付详情</h3>
          <div className="space-y-3">
            <div className="flex justify-between">
              <span className="text-gray-600">支付单号：</span>
              <span className="font-mono text-sm">{paymentInfo.transactionId}</span>
            </div>
            {orderId && (
              <div className="flex justify-between">
                <span className="text-gray-600">订单号：</span>
                <span className="font-mono text-sm">{orderId}</span>
              </div>
            )}
            <div className="flex justify-between">
              <span className="text-gray-600">支付金额：</span>
              <span className="font-semibold text-red-600">
                ¥{paymentInfo.amount?.toFixed(2) || '0.00'}
              </span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-600">支付方式：</span>
              <span>{paymentInfo.paymentMethod || '-'}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-600">创建时间：</span>
              <span>{new Date(paymentInfo.createdAt).toLocaleString()}</span>
            </div>
            {paymentInfo.completedAt && (
              <div className="flex justify-between">
                <span className="text-gray-600">完成时间：</span>
                <span>{new Date(paymentInfo.completedAt).toLocaleString()}</span>
              </div>
            )}
            {paymentInfo.channelTransactionId && (
              <div className="flex justify-between">
                <span className="text-gray-600">渠道单号：</span>
                <span className="font-mono text-sm">{paymentInfo.channelTransactionId}</span>
              </div>
            )}
          </div>
        </div>
      )}

      {/* 操作按钮 */}
      <div className="flex space-x-4">
        {status === 'FAILED' && (
          <>
            <button
              onClick={handleRetryPayment}
              className="flex-1 px-4 py-3 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
            >
              重新支付
            </button>
            <button
              onClick={handleViewOrder}
              className="flex-1 px-4 py-3 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
            >
              查看订单
            </button>
          </>
        )}
        {status === 'COMPLETED' && (
          <>
            <button
              onClick={handleViewOrder}
              className="flex-1 px-4 py-3 bg-green-600 text-white rounded-md hover:bg-green-700 transition-colors"
            >
              查看订单详情
            </button>
            <button
              onClick={handleGoHome}
              className="flex-1 px-4 py-3 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
            >
              返回首页
            </button>
          </>
        )}
        {(status === 'CANCELLED' || status === 'EXPIRED') && (
          <>
            <button
              onClick={handleRetryPayment}
              className="flex-1 px-4 py-3 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
            >
              重新支付
            </button>
            <button
              onClick={handleGoHome}
              className="flex-1 px-4 py-3 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
            >
              返回首页
            </button>
          </>
        )}
        {(status === 'PENDING' || status === 'PROCESSING') && (
          <button
            onClick={handleGoHome}
            className="w-full px-4 py-3 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
          >
            稍后再说
          </button>
        )}
      </div>

      {/* 客服联系方式 */}
      <div className="mt-8 pt-6 border-t border-gray-200 text-center">
        <p className="text-sm text-gray-500">
          如有问题，请联系客服：
        </p>
        <p className="text-sm text-gray-600 mt-1">
          电话：400-888-8888 | 邮箱：support@example.com
        </p>
      </div>
    </div>
  );
}