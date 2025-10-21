import React, { useState, useEffect } from 'react';
import { OrderDTO, OrderStatus } from '@/types/order';
import { orderService } from '@/services/orderService';
import { formatCurrency, formatDateTime } from '@/utils/format';

interface OrderHistoryProps {
  userId?: string;
  merchantId?: string;
  limit?: number;
}

const OrderHistory: React.FC<OrderHistoryProps> = ({
  userId,
  merchantId,
  limit = 10
}) => {
  const [orders, setOrders] = useState<OrderDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [hasMore, setHasMore] = useState(true);
  const [page, setPage] = useState(0);

  useEffect(() => {
    loadOrders();
  }, [userId, merchantId]);

  const loadOrders = async (pageNum = 0) => {
    try {
      setLoading(true);
      setError(null);

      let response;
      if (merchantId) {
        response = await orderService.getOrdersByMerchantId(
          merchantId,
          pageNum,
          limit
        );
      } else if (userId) {
        response = await orderService.getOrdersByUserId(
          userId,
          pageNum,
          limit
        );
      }

      if (response?.success && response.data) {
        const newOrders = pageNum === 0 ? response.data.content : [...orders, ...response.data.content];
        setOrders(newOrders);
        setHasMore(!response.data.last);
        setPage(pageNum);
      } else {
        setError('获取订单列表失败');
      }
    } catch (err) {
      setError('加载订单列表失败，请重试');
      console.error('Failed to load orders:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleLoadMore = () => {
    if (!loading && hasMore) {
      loadOrders(page + 1);
    }
  };

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'PENDING':
        return 'text-yellow-600 bg-yellow-100';
      case 'PAYING':
        return 'text-blue-600 bg-blue-100';
      case 'PAID':
      case 'COMPLETED':
        return 'text-green-600 bg-green-100';
      case 'PAYMENT_FAILED':
      case 'CANCELLED':
      case 'REFUNDED':
        return 'text-red-600 bg-red-100';
      case 'REFUNDING':
        return 'text-orange-600 bg-orange-100';
      default:
        return 'text-gray-600 bg-gray-100';
    }
  };

  const getStatusText = (status: string) => {
    const statusMap: Record<string, string> = {
      'PENDING': '待支付',
      'PAYING': '支付中',
      'PAID': '已支付',
      'PAYMENT_FAILED': '支付失败',
      'CANCELLED': '已取消',
      'REFUNDING': '退款中',
      'REFUNDED': '已退款',
      'COMPLETED': '已完成'
    };
    return statusMap[status] || status;
  };

  const handleRetryPayment = async (orderId: string) => {
    try {
      // 跳转到支付页面或发起支付
      window.location.href = `/payment/${orderId}`;
    } catch (err) {
      console.error('Failed to retry payment:', err);
    }
  };

  const handleViewDetail = (orderId: string) => {
    window.location.href = `/orders/${orderId}`;
  };

  if (loading && orders.length === 0) {
    return (
      <div className="flex justify-center items-center py-8">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600"></div>
        <span className="ml-2 text-gray-600">加载中...</span>
      </div>
    );
  }

  if (error) {
    return (
      <div className="text-center py-8">
        <div className="text-red-600 mb-4">{error}</div>
        <button
          onClick={() => loadOrders()}
          className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition-colors"
        >
          重试
        </button>
      </div>
    );
  }

  if (orders.length === 0) {
    return (
      <div className="text-center py-8">
        <div className="text-gray-500">暂无订单记录</div>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <h3 className="text-lg font-semibold text-gray-900">订单历史</h3>

      <div className="space-y-3">
        {orders.map((order) => (
          <div
            key={order.orderId}
            className="bg-white border border-gray-200 rounded-lg p-4 hover:shadow-md transition-shadow"
          >
            <div className="flex justify-between items-start mb-3">
              <div className="flex-1">
                <div className="flex items-center gap-2 mb-1">
                  <span className="text-sm text-gray-500">订单号：</span>
                  <span className="font-mono text-sm">{order.orderId}</span>
                  {order.merchantOrderId && (
                    <>
                      <span className="text-gray-400">|</span>
                      <span className="text-sm text-gray-500">商户订单号：</span>
                      <span className="font-mono text-sm">{order.merchantOrderId}</span>
                    </>
                  )}
                </div>

                <div className="text-lg font-medium text-gray-900 mb-1">
                  {order.subject}
                </div>

                {order.description && (
                  <div className="text-sm text-gray-600 mb-2">
                    {order.description}
                  </div>
                )}

                <div className="flex items-center gap-4 text-sm text-gray-500">
                  <span>创建时间：{formatDateTime(order.createdAt)}</span>
                  {order.completedAt && (
                    <span>完成时间：{formatDateTime(order.completedAt)}</span>
                  )}
                </div>
              </div>

              <div className="text-right">
                <div className="text-2xl font-bold text-gray-900 mb-2">
                  {formatCurrency(order.orderAmount, order.currency)}
                </div>
                <div className={`inline-flex px-2 py-1 text-xs font-semibold rounded-full ${getStatusColor(order.status)}`}>
                  {getStatusText(order.status)}
                </div>
              </div>
            </div>

            {/* 订单项展示 */}
            {order.orderItems && order.orderItems.length > 0 && (
              <div className="border-t pt-3 mb-3">
                <div className="text-sm text-gray-600 mb-2">商品明细：</div>
                <div className="space-y-1">
                  {order.orderItems.slice(0, 3).map((item) => (
                    <div key={item.orderItemId} className="flex justify-between text-sm">
                      <span className="text-gray-700">
                        {item.productName} x {item.quantity}
                      </span>
                      <span className="text-gray-900">
                        {formatCurrency(item.totalPrice, order.currency)}
                      </span>
                    </div>
                  ))}
                  {order.orderItems.length > 3 && (
                    <div className="text-sm text-gray-500">
                      还有 {order.orderItems.length - 3} 件商品...
                    </div>
                  )}
                </div>
              </div>
            )}

            {/* 操作按钮 */}
            <div className="flex justify-between items-center border-t pt-3">
              <button
                onClick={() => handleViewDetail(order.orderId)}
                className="text-blue-600 hover:text-blue-800 text-sm font-medium transition-colors"
              >
                查看详情
              </button>

              {(order.status === 'PENDING' || order.status === 'PAYMENT_FAILED') && (
                <button
                  onClick={() => handleRetryPayment(order.orderId)}
                  className="px-4 py-2 bg-blue-600 text-white text-sm rounded hover:bg-blue-700 transition-colors"
                >
                  {order.status === 'PAYMENT_FAILED' ? '重新支付' : '立即支付'}
                </button>
              )}
            </div>
          </div>
        ))}
      </div>

      {/* 加载更多按钮 */}
      {hasMore && (
        <div className="text-center py-4">
          <button
            onClick={handleLoadMore}
            disabled={loading}
            className="px-6 py-2 bg-gray-100 text-gray-700 rounded hover:bg-gray-200 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          >
            {loading ? '加载中...' : '加载更多'}
          </button>
        </div>
      )}
    </div>
  );
};

export default OrderHistory;