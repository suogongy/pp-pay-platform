'use client';

import React, { useState, useEffect } from 'react';
import { useSearchParams } from 'next/navigation';
import PaymentStatus from '@/components/payment/PaymentStatus';

export default function PaymentResultPage() {
  const searchParams = useSearchParams();
  const [paymentId, setPaymentId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const paymentIdParam = searchParams.get('paymentId');
    const orderId = searchParams.get('orderId');
    const status = searchParams.get('status');

    if (paymentIdParam) {
      setPaymentId(paymentIdParam);
    } else if (orderId && status) {
      // 如果只有订单ID和状态，尝试查找对应的支付记录
      findPaymentByOrder(orderId);
    } else {
      setError('缺少必要的支付信息');
    }
  }, [searchParams]);

  // 根据订单查找支付记录
  const findPaymentByOrder = async (orderId: string) => {
    try {
      const response = await fetch(`/api/payment/by-order/${orderId}`);
      const result = await response.json();

      if (result.success && result.data) {
        setPaymentId(result.data.transactionId);
      } else {
        setError('无法找到对应的支付记录');
      }
    } catch (error) {
      console.error('Find payment by order error:', error);
      setError('查询支付记录失败');
    }
  };

  // 处理支付完成
  const handlePaymentComplete = () => {
    // 可以跳转到订单详情页或其他页面
    const orderId = searchParams.get('orderId');
    if (orderId) {
      window.location.href = `/orders/${orderId}?success=true`;
    } else {
      window.location.href = '/orders';
    }
  };

  // 处理支付取消
  const handlePaymentCancel = () => {
    const orderId = searchParams.get('orderId');
    if (orderId) {
      window.location.href = `/orders/${orderId}?cancelled=true`;
    } else {
      window.location.href = '/orders';
    }
  };

  if (error) {
    return (
      <div className="min-h-screen bg-gray-50 flex items-center justify-center">
        <div className="max-w-md w-full bg-white rounded-lg shadow-lg p-6 text-center">
          <div className="text-red-600 text-4xl mb-4">⚠️</div>
          <h2 className="text-xl font-semibold text-gray-900 mb-2">支付结果查询失败</h2>
          <p className="text-gray-600 mb-6">{error}</p>
          <div className="space-y-3">
            <button
              onClick={() => window.location.reload()}
              className="w-full px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
            >
              重试
            </button>
            <button
              onClick={() => window.location.href = '/orders'}
              className="w-full px-4 py-2 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
            >
              查看订单
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (!paymentId) {
    return (
      <div className="min-h-screen bg-gray-50 flex items-center justify-center">
        <div className="text-center">
          <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600 mx-auto mb-4"></div>
          <p className="text-gray-600">正在查询支付结果...</p>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <div className="container mx-auto px-4">
        <div className="text-center mb-8">
          <h1 className="text-3xl font-bold text-gray-900">支付结果</h1>
          <p className="text-gray-600 mt-2">您的支付状态如下</p>
        </div>

        <div className="max-w-2xl mx-auto">
          <PaymentStatus
            paymentId={paymentId}
            orderId={searchParams.get('orderId') || undefined}
            onComplete={handlePaymentComplete}
            onCancel={handlePaymentCancel}
          />
        </div>

        {/* 相关操作 */}
        <div className="max-w-2xl mx-auto mt-8">
          <div className="bg-white rounded-lg shadow p-6">
            <h3 className="text-lg font-medium text-gray-900 mb-4">相关操作</h3>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              <button
                onClick={() => window.location.href = '/orders'}
                className="px-4 py-2 bg-gray-100 text-gray-700 rounded-md hover:bg-gray-200 transition-colors text-center"
              >
                查看所有订单
              </button>
              <button
                onClick={() => window.location.href = '/payment/history'}
                className="px-4 py-2 bg-gray-100 text-gray-700 rounded-md hover:bg-gray-200 transition-colors text-center"
              >
                支付历史记录
              </button>
              <button
                onClick={() => window.location.href = '/help'}
                className="px-4 py-2 bg-gray-100 text-gray-700 rounded-md hover:bg-gray-200 transition-colors text-center"
              >
                需要帮助
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}