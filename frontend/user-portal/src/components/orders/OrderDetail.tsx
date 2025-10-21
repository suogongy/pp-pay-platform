import React, { useState, useEffect } from 'react';
import { OrderDTO } from '@/types/order';
import { orderService } from '@/services/orderService';
import OrderStatus from './OrderStatus';
import { formatCurrency, formatDateTime } from '@/utils/format';

interface OrderDetailProps {
  orderId: string;
  onBack?: () => void;
}

const OrderDetail: React.FC<OrderDetailProps> = ({ orderId, onBack }) => {
  const [order, setOrder] = useState<OrderDTO | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionLoading, setActionLoading] = useState(false);

  useEffect(() => {
    loadOrderDetail();
  }, [orderId]);

  const loadOrderDetail = async () => {
    try {
      setLoading(true);
      setError(null);

      const response = await orderService.getOrder(orderId);
      if (response?.success && response.data) {
        setOrder(response.data);
      } else {
        setError('获取订单详情失败');
      }
    } catch (err) {
      setError('加载订单详情失败，请重试');
      console.error('Failed to load order detail:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleRetryPayment = async () => {
    if (!order) return;

    try {
      setActionLoading(true);
      // 跳转到支付页面
      window.location.href = `/payment/${order.orderId}`;
    } catch (err) {
      console.error('Failed to retry payment:', err);
    } finally {
      setActionLoading(false);
    }
  };

  const handleCancelOrder = async () => {
    if (!order) return;

    const cancelReason = prompt('请输入取消原因：');
    if (!cancelReason?.trim()) return;

    try {
      setActionLoading(true);
      const response = await orderService.cancelOrder(order.orderId, cancelReason.trim());
      if (response?.success) {
        // 重新加载订单详情
        await loadOrderDetail();
        alert('订单取消成功');
      } else {
        alert('取消订单失败：' + response?.message);
      }
    } catch (err) {
      console.error('Failed to cancel order:', err);
      alert('取消订单失败，请重试');
    } finally {
      setActionLoading(false);
    }
  };

  const handleRequestRefund = async () => {
    if (!order) return;

    const refundAmount = prompt(`请输入退款金额（最大：${formatCurrency(order.orderAmount, order.currency)}）：`);
    if (!refundAmount) return;

    const amount = parseFloat(refundAmount);
    if (isNaN(amount) || amount <= 0 || amount > order.orderAmount) {
      alert('退款金额无效');
      return;
    }

    const refundReason = prompt('请输入退款原因：');
    if (!refundReason?.trim()) return;

    try {
      setActionLoading(true);
      const response = await orderService.requestRefund(
        order.orderId,
        `REF-${Date.now()}`,
        amount,
        refundReason.trim()
      );

      if (response?.success) {
        // 重新加载订单详情
        await loadOrderDetail();
        alert('退款申请成功');
      } else {
        alert('申请退款失败：' + response?.message);
      }
    } catch (err) {
      console.error('Failed to request refund:', err);
      alert('申请退款失败，请重试');
    } finally {
      setActionLoading(false);
    }
  };

  if (loading) {
    return (
      <div className="flex justify-center items-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600"></div>
        <span className="ml-2 text-gray-600">加载中...</span>
      </div>
    );
  }

  if (error) {
    return (
      <div className="text-center py-12">
        <div className="text-red-600 mb-4">{error}</div>
        <button
          onClick={loadOrderDetail}
          className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition-colors mr-2"
        >
          重试
        </button>
        {onBack && (
          <button
            onClick={onBack}
            className="px-4 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300 transition-colors"
          >
            返回
          </button>
        )}
      </div>
    );
  }

  if (!order) {
    return (
      <div className="text-center py-12">
        <div className="text-gray-500 mb-4">订单不存在</div>
        {onBack && (
          <button
            onClick={onBack}
            className="px-4 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300 transition-colors"
          >
            返回
          </button>
        )}
      </div>
    );
  }

  return (
    <div className="max-w-4xl mx-auto">
      {/* 头部 */}
      <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6 mb-4">
        <div className="flex justify-between items-start mb-4">
          {onBack && (
            <button
              onClick={onBack}
              className="text-gray-600 hover:text-gray-800 transition-colors"
            >
              ← 返回列表
            </button>
          )}
          <OrderStatus status={order.status} size="lg" />
        </div>

        <div className="space-y-2">
          <div className="flex items-center gap-4">
            <span className="text-sm text-gray-500">订单号：</span>
            <span className="font-mono text-sm">{order.orderId}</span>
          </div>
          {order.merchantOrderId && (
            <div className="flex items-center gap-4">
              <span className="text-sm text-gray-500">商户订单号：</span>
              <span className="font-mono text-sm">{order.merchantOrderId}</span>
            </div>
          )}
          <div className="flex items-center gap-4">
            <span className="text-sm text-gray-500">创建时间：</span>
            <span className="text-sm">{formatDateTime(order.createdAt)}</span>
          </div>
          {order.completedAt && (
            <div className="flex items-center gap-4">
              <span className="text-sm text-gray-500">完成时间：</span>
              <span className="text-sm">{formatDateTime(order.completedAt)}</span>
            </div>
          )}
          {order.cancelledAt && (
            <div className="flex items-center gap-4">
              <span className="text-sm text-gray-500">取消时间：</span>
              <span className="text-sm">{formatDateTime(order.cancelledAt)}</span>
            </div>
          )}
        </div>
      </div>

      {/* 订单信息 */}
      <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6 mb-4">
        <h3 className="text-lg font-semibold text-gray-900 mb-4">订单信息</h3>
        <div className="space-y-3">
          <div>
            <span className="text-sm text-gray-500">订单标题：</span>
            <span className="ml-2 text-gray-900">{order.subject}</span>
          </div>
          {order.description && (
            <div>
              <span className="text-sm text-gray-500">订单描述：</span>
              <span className="ml-2 text-gray-900">{order.description}</span>
            </div>
          )}
          <div className="flex justify-between items-center pt-3 border-t">
            <span className="text-lg text-gray-700">订单总额：</span>
            <span className="text-2xl font-bold text-gray-900">
              {formatCurrency(order.orderAmount, order.currency)}
            </span>
          </div>
        </div>
      </div>

      {/* 商品明细 */}
      {order.orderItems && order.orderItems.length > 0 && (
        <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6 mb-4">
          <h3 className="text-lg font-semibold text-gray-900 mb-4">商品明细</h3>
          <div className="space-y-3">
            {order.orderItems.map((item) => (
              <div key={item.orderItemId} className="flex justify-between items-center py-3 border-b last:border-b-0">
                <div className="flex-1">
                  <div className="font-medium text-gray-900">{item.productName}</div>
                  {item.productDescription && (
                    <div className="text-sm text-gray-600 mt-1">{item.productDescription}</div>
                  )}
                  <div className="text-sm text-gray-500 mt-1">
                    单价：{formatCurrency(item.unitPrice, order.currency)} × {item.quantity}
                  </div>
                </div>
                <div className="text-right">
                  <div className="font-medium text-gray-900">
                    {formatCurrency(item.totalPrice, order.currency)}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 支付记录 */}
      {order.orderPayments && order.orderPayments.length > 0 && (
        <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6 mb-4">
          <h3 className="text-lg font-semibold text-gray-900 mb-4">支付记录</h3>
          <div className="space-y-3">
            {order.orderPayments.map((payment) => (
              <div key={payment.orderPaymentId} className="flex justify-between items-center py-3 border-b last:border-b-0">
                <div className="flex-1">
                  <div className="flex items-center gap-2">
                    <span className="text-sm text-gray-500">交易号：</span>
                    <span className="font-mono text-sm">{payment.paymentTransactionId}</span>
                  </div>
                  <div className="text-sm text-gray-500 mt-1">
                    创建时间：{formatDateTime(payment.createdAt)}
                  </div>
                  {payment.paidAt && (
                    <div className="text-sm text-gray-500">
                      支付时间：{formatDateTime(payment.paidAt)}
                    </div>
                  )}
                  {payment.failureReason && (
                    <div className="text-sm text-red-600 mt-1">
                      失败原因：{payment.failureReason}
                    </div>
                  )}
                </div>
                <div className="text-right">
                  <OrderStatus status={payment.status} size="sm" />
                  <div className="mt-1">
                    {formatCurrency(payment.amount, order.currency)}
                  </div>
                  {payment.paidAmount && payment.paidAmount !== payment.amount && (
                    <div className="text-sm text-gray-500">
                      实付：{formatCurrency(payment.paidAmount, order.currency)}
                    </div>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 操作按钮 */}
      <div className="bg-white rounded-lg shadow-sm border border-gray-200 p-6">
        <div className="flex justify-center gap-4">
          {(order.status === 'PENDING' || order.status === 'PAYMENT_FAILED') && (
            <button
              onClick={handleRetryPayment}
              disabled={actionLoading}
              className="px-6 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {actionLoading ? '处理中...' : (order.status === 'PAYMENT_FAILED' ? '重新支付' : '立即支付')}
            </button>
          )}

          {(order.status === 'PENDING' || order.status === 'PAYMENT_FAILED') && (
            <button
              onClick={handleCancelOrder}
              disabled={actionLoading}
              className="px-6 py-2 bg-gray-200 text-gray-700 rounded hover:bg-gray-300 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {actionLoading ? '处理中...' : '取消订单'}
            </button>
          )}

          {order.status === 'PAID' || order.status === 'COMPLETED' ? (
            <button
              onClick={handleRequestRefund}
              disabled={actionLoading}
              className="px-6 py-2 bg-orange-600 text-white rounded hover:bg-orange-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
            >
              {actionLoading ? '处理中...' : '申请退款'}
            </button>
          ) : null}
        </div>
      </div>
    </div>
  );
};

export default OrderDetail;