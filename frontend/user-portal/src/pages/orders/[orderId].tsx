import React, { useState, useEffect } from 'react';
import { useRouter } from 'next/router';
import OrderDetail from '@/components/orders/OrderDetail';
import { useAuth } from '@/hooks/useAuth';

const OrderDetailPage: React.FC = () => {
  const router = useRouter();
  const { user, loading: authLoading } = useAuth();
  const { orderId } = router.query;

  useEffect(() => {
    if (!authLoading && !user) {
      router.push('/auth/login');
    }
  }, [user, authLoading, router]);

  const handleBackToList = () => {
    router.push('/orders/history');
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

  if (!orderId || Array.isArray(orderId)) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="text-center">
          <h1 className="text-2xl font-bold text-gray-900 mb-4">无效的订单ID</h1>
          <button
            onClick={handleBackToList}
            className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition-colors"
          >
            返回订单列表
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-gray-50 py-8">
      <OrderDetail
        orderId={orderId as string}
        onBack={handleBackToList}
      />
    </div>
  );
};

export default OrderDetailPage;