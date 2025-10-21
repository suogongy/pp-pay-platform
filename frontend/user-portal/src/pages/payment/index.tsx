'use client';

import React, { useState, useEffect } from 'react';
import { useSearchParams } from 'next/navigation';
import PaymentForm from '@/components/payment/PaymentForm';
import PaymentStatus from '@/components/payment/PaymentStatus';
import { PaymentStatus as PaymentStatusType } from '@/types/payment';

export default function PaymentPage() {
  const searchParams = useSearchParams();
  const [paymentData, setPaymentData] = useState<any>(null);
  const [paymentId, setPaymentId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  // 从URL参数获取订单信息
  const orderId = searchParams.get('orderId');
  const paymentIdParam = searchParams.get('paymentId');
  const amount = searchParams.get('amount');
  const subject = searchParams.get('subject');
  const description = searchParams.get('description');
  const currency = searchParams.get('currency') || 'CNY';

  useEffect(() => {
    if (paymentIdParam) {
      // 如果有支付ID，显示支付状态页面
      setPaymentId(paymentIdParam);
      setLoading(false);
    } else if (orderId) {
      // 如果有订单ID，获取订单信息
      fetchOrderInfo();
    } else {
      setError('缺少必要的参数');
      setLoading(false);
    }
  }, [orderId, paymentIdParam]);

  // 获取订单信息
  const fetchOrderInfo = async () => {
    try {
      const response = await fetch(`/api/orders/${orderId}`);
      const result = await response.json();

      if (result.success) {
        setPaymentData(result.data);
      } else {
        // 如果API失败，使用URL参数作为备选
        setPaymentData({
          orderId,
          amount: amount ? parseFloat(amount) : 0,
          subject: subject || '订单支付',
          description: description || '',
          currency
        });
      }
    } catch (error) {
      console.error('Fetch order info error:', error);
      // 使用URL参数作为备选
      setPaymentData({
        orderId,
        amount: amount ? parseFloat(amount) : 0,
        subject: subject || '订单支付',
        description: description || '',
        currency
      });
    } finally {
      setLoading(false);
    }
  };

  // 处理支付成功
  const handlePaymentSuccess = (paymentId: string) => {
    setPaymentId(paymentId);
    // 更新URL，但不刷新页面
    const newUrl = new URL(window.location.href);
    newUrl.searchParams.set('paymentId', paymentId);
    newUrl.searchParams.delete('orderId');
    window.history.replaceState({}, '', newUrl.toString());
  };

  // 处理支付错误
  const handlePaymentError = (errorMessage: string) => {
    setError(errorMessage);
  };

  // 处理支付取消
  const handlePaymentCancel = () => {
    // 可以返回订单页面或其他页面
    if (orderId) {
      window.location.href = `/orders/${orderId}`;
    } else {
      window.location.href = '/';
    }
  };

  // 处理支付状态变化
  const handleStatusChange = (status: PaymentStatusType) => {
    console.log('Payment status changed:', status);
  };

  // 处理支付完成
  const handlePaymentComplete = () => {
    console.log('Payment completed');
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-gray-50 flex items-center justify-center">
        <div className="text-center">
          <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600 mx-auto mb-4"></div>
          <p className="text-gray-600">正在加载支付信息...</p>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="min-h-screen bg-gray-50 flex items-center justify-center">
        <div className="max-w-md w-full bg-white rounded-lg shadow-lg p-6 text-center">
          <div className="text-red-600 text-4xl mb-4">⚠️</div>
          <h2 className="text-xl font-semibold text-gray-900 mb-2">加载失败</h2>
          <p className="text-gray-600 mb-6">{error}</p>
          <div className="space-y-3">
            <button
              onClick={() => window.location.reload()}
              className="w-full px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700 transition-colors"
            >
              重试
            </button>
            <button
              onClick={() => window.history.back()}
              className="w-full px-4 py-2 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 transition-colors"
            >
              返回上页
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <div className="container mx-auto px-4">
        {/* 页面标题 */}
        <div className="text-center mb-8">
          <h1 className="text-3xl font-bold text-gray-900">
            {paymentId ? '支付结果' : '安全支付'}
          </h1>
          <p className="text-gray-600 mt-2">
            {paymentId
              ? '您的支付状态如下'
              : '请确认支付信息并选择支付方式'
            }
          </p>
        </div>

        {/* 支付表单或状态显示 */}
        <div className="max-w-4xl mx-auto">
          {paymentId ? (
            <PaymentStatus
              paymentId={paymentId}
              orderId={orderId || undefined}
              onStatusChange={handleStatusChange}
              onComplete={handlePaymentComplete}
              onCancel={handlePaymentCancel}
            />
          ) : paymentData ? (
            <PaymentForm
              orderId={paymentData.orderId}
              amount={paymentData.amount}
              currency={paymentData.currency}
              subject={paymentData.subject}
              description={paymentData.description}
              onPaymentSuccess={handlePaymentSuccess}
              onPaymentError={handlePaymentError}
              onPaymentCancel={handlePaymentCancel}
            />
          ) : null}
        </div>

        {/* 安全提示 */}
        {!paymentId && (
          <div className="max-w-2xl mx-auto mt-8 bg-blue-50 border border-blue-200 rounded-lg p-4">
            <div className="flex">
              <div className="flex-shrink-0">
                <svg className="h-5 w-5 text-blue-400" viewBox="0 0 20 20" fill="currentColor">
                  <path fillRule="evenodd" d="M18 10a8 8 0 11-16 0 8 8 0 0116 0zm-7-4a1 1 0 11-2 0 1 1 0 012 0zM9 9a1 1 0 000 2v3a1 1 0 001 1h1a1 1 0 100-2v-3a1 1 0 00-1-1H9z" clipRule="evenodd" />
                </svg>
              </div>
              <div className="ml-3">
                <h3 className="text-sm font-medium text-blue-800">安全支付提示</h3>
                <div className="mt-2 text-sm text-blue-700">
                  <ul className="list-disc list-inside space-y-1">
                    <li>请确保您在安全的网络环境中进行支付</li>
                    <li>不要在公共设备上保存支付信息</li>
                    <li>支付过程中请勿关闭浏览器窗口</li>
                    <li>如有疑问请联系客服：400-888-8888</li>
                  </ul>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* 页脚 */}
        <div className="text-center mt-12 text-sm text-gray-500">
          <p>© 2024 PP支付平台. All rights reserved.</p>
          <div className="mt-2 space-x-4">
            <a href="/privacy" className="hover:text-gray-700">隐私政策</a>
            <a href="/terms" className="hover:text-gray-700">服务条款</a>
            <a href="/help" className="hover:text-gray-700">帮助中心</a>
            <a href="/contact" className="hover:text-gray-700">联系我们</a>
          </div>
        </div>
      </div>
    </div>
  );
}