import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import OrderHistory from '@/components/orders/OrderHistory';
import { useAuth } from '@/hooks/useAuth';

const OrdersPage: React.FC = () => {
  const router = useRouter();
  const { user, loading: authLoading } = useAuth();
  const [showRecentOnly, setShowRecentOnly] = useState(true);

  useEffect(() => {
    if (!authLoading && !user) {
      router.push('/auth/login');
    }
  }, [user, authLoading, router]);

  const handleViewAllOrders = () => {
    router.push('/orders/history');
  };

  const handleCreateNewOrder = () => {
    router.push('/payment');
  };

  if (authLoading) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-600"></div>
      </div>
    );
  }

  if (!user) {
    return null;
  }

  return (
    <div className="min-h-screen bg-gray-50">
      {/* 头部 */}
      <div className="bg-white shadow-sm border-b">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex justify-between items-center py-4">
            <h1 className="text-2xl font-bold text-gray-900">订单管理</h1>
            <div className="flex gap-4">
              <button
                onClick={handleCreateNewOrder}
                className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition-colors"
              >
                创建订单
              </button>
              <button
                onClick={() => router.push('/')}
                className="text-gray-600 hover:text-gray-800 transition-colors"
              >
                返回首页
              </button>
            </div>
          </div>
        </div>
      </div>

      {/* 主体内容 */}
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* 快速统计卡片 */}
        <div className="grid grid-cols-1 md:grid-cols-4 gap-6 mb-8">
          <div className="bg-white rounded-lg shadow-sm border p-6">
            <div className="flex items-center">
              <div className="p-3 bg-blue-100 rounded-full">
                <span className="text-blue-600">📋</span>
              </div>
              <div className="ml-4">
                <p className="text-sm text-gray-500">全部订单</p>
                <p className="text-2xl font-bold text-gray-900">--</p>
              </div>
            </div>
          </div>

          <div className="bg-white rounded-lg shadow-sm border p-6">
            <div className="flex items-center">
              <div className="p-3 bg-yellow-100 rounded-full">
                <span className="text-yellow-600">⏳</span>
              </div>
              <div className="ml-4">
                <p className="text-sm text-gray-500">待支付</p>
                <p className="text-2xl font-bold text-gray-900">--</p>
              </div>
            </div>
          </div>

          <div className="bg-white rounded-lg shadow-sm border p-6">
            <div className="flex items-center">
              <div className="p-3 bg-green-100 rounded-full">
                <span className="text-green-600">✅</span>
              </div>
              <div className="ml-4">
                <p className="text-sm text-gray-500">已完成</p>
                <p className="text-2xl font-bold text-gray-900">--</p>
              </div>
            </div>
          </div>

          <div className="bg-white rounded-lg shadow-sm border p-6">
            <div className="flex items-center">
              <div className="p-3 bg-red-100 rounded-full">
                <span className="text-red-600">❌</span>
              </div>
              <div className="ml-4">
                <p className="text-sm text-gray-500">已取消</p>
                <p className="text-2xl font-bold text-gray-900">--</p>
              </div>
            </div>
          </div>
        </div>

        {/* 订单列表 */}
        <div className="bg-white rounded-lg shadow-sm border">
          <div className="border-b border-gray-200 px-6 py-4">
            <div className="flex justify-between items-center">
              <h2 className="text-lg font-semibold text-gray-900">
                {showRecentOnly ? '最近订单' : '全部订单'}
              </h2>
              <div className="flex gap-4">
                <button
                  onClick={() => setShowRecentOnly(!showRecentOnly)}
                  className="text-sm text-blue-600 hover:text-blue-800 transition-colors"
                >
                  {showRecentOnly ? '查看全部订单' : '只看最近订单'}
                </button>
                <button
                  onClick={handleViewAllOrders}
                  className="text-sm text-gray-600 hover:text-gray-800 transition-colors"
                >
                  订单历史
                </button>
              </div>
            </div>
          </div>

          <div className="p-6">
            <OrderHistory
              userId={user.userId}
              limit={showRecentOnly ? 5 : 20}
            />
          </div>
        </div>

        {/* 常用操作 */}
        <div className="mt-8 grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
          <div className="bg-white rounded-lg shadow-sm border p-6 text-center hover:shadow-md transition-shadow cursor-pointer">
            <div className="w-12 h-12 bg-blue-100 rounded-full flex items-center justify-center mx-auto mb-4">
              <span className="text-blue-600 text-xl">🛒</span>
            </div>
            <h3 className="font-medium text-gray-900 mb-2">创建订单</h3>
            <p className="text-sm text-gray-600">快速创建新的支付订单</p>
          </div>

          <div className="bg-white rounded-lg shadow-sm border p-6 text-center hover:shadow-md transition-shadow cursor-pointer">
            <div className="w-12 h-12 bg-green-100 rounded-full flex items-center justify-center mx-auto mb-4">
              <span className="text-green-600 text-xl">📊</span>
            </div>
            <h3 className="font-medium text-gray-900 mb-2">订单统计</h3>
            <p className="text-sm text-gray-600">查看详细的订单统计信息</p>
          </div>

          <div className="bg-white rounded-lg shadow-sm border p-6 text-center hover:shadow-md transition-shadow cursor-pointer">
            <div className="w-12 h-12 bg-purple-100 rounded-full flex items-center justify-center mx-auto mb-4">
              <span className="text-purple-600 text-xl">💳</span>
            </div>
            <h3 className="font-medium text-gray-900 mb-2">支付管理</h3>
            <p className="text-sm text-gray-600">管理支付方式和交易记录</p>
          </div>

          <div className="bg-white rounded-lg shadow-sm border p-6 text-center hover:shadow-md transition-shadow cursor-pointer">
            <div className="w-12 h-12 bg-orange-100 rounded-full flex items-center justify-center mx-auto mb-4">
              <span className="text-orange-600 text-xl">🔄</span>
            </div>
            <h3 className="font-medium text-gray-900 mb-2">退款管理</h3>
            <p className="text-sm text-gray-600">查看和处理退款申请</p>
          </div>
        </div>
      </div>
    </div>
  );
};

export default OrdersPage;