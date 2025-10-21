import React from 'react';

interface OrderStatusProps {
  status: string;
  showText?: boolean;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

const OrderStatus: React.FC<OrderStatusProps> = ({
  status,
  showText = true,
  size = 'md',
  className = ''
}) => {
  const getStatusConfig = (status: string) => {
    switch (status) {
      case 'PENDING':
        return {
          color: 'yellow',
          bgColor: 'bg-yellow-100',
          textColor: 'text-yellow-800',
          borderColor: 'border-yellow-300',
          text: '待支付',
          icon: '⏳'
        };
      case 'PAYING':
        return {
          color: 'blue',
          bgColor: 'bg-blue-100',
          textColor: 'text-blue-800',
          borderColor: 'border-blue-300',
          text: '支付中',
          icon: '💳'
        };
      case 'PAID':
        return {
          color: 'green',
          bgColor: 'bg-green-100',
          textColor: 'text-green-800',
          borderColor: 'border-green-300',
          text: '已支付',
          icon: '✅'
        };
      case 'PAYMENT_FAILED':
        return {
          color: 'red',
          bgColor: 'bg-red-100',
          textColor: 'text-red-800',
          borderColor: 'border-red-300',
          text: '支付失败',
          icon: '❌'
        };
      case 'CANCELLED':
        return {
          color: 'gray',
          bgColor: 'bg-gray-100',
          textColor: 'text-gray-800',
          borderColor: 'border-gray-300',
          text: '已取消',
          icon: '🚫'
        };
      case 'REFUNDING':
        return {
          color: 'orange',
          bgColor: 'bg-orange-100',
          textColor: 'text-orange-800',
          borderColor: 'border-orange-300',
          text: '退款中',
          icon: '🔄'
        };
      case 'REFUNDED':
        return {
          color: 'purple',
          bgColor: 'bg-purple-100',
          textColor: 'text-purple-800',
          borderColor: 'border-purple-300',
          text: '已退款',
          icon: '↩️'
        };
      case 'COMPLETED':
        return {
          color: 'green',
          bgColor: 'bg-green-100',
          textColor: 'text-green-800',
          borderColor: 'border-green-300',
          text: '已完成',
          icon: '🎉'
        };
      default:
        return {
          color: 'gray',
          bgColor: 'bg-gray-100',
          textColor: 'text-gray-800',
          borderColor: 'border-gray-300',
          text: status,
          icon: '📋'
        };
    }
  };

  const getSizeClasses = (size: string) => {
    switch (size) {
      case 'sm':
        return 'px-2 py-1 text-xs';
      case 'md':
        return 'px-3 py-1 text-sm';
      case 'lg':
        return 'px-4 py-2 text-base';
      default:
        return 'px-3 py-1 text-sm';
    }
  };

  const config = getStatusConfig(status);
  const sizeClasses = getSizeClasses(size);

  return (
    <div className={`inline-flex items-center gap-1 ${config.bgColor} ${config.textColor} ${config.borderColor} border ${sizeClasses} rounded-full font-medium ${className}`}>
      <span className="text-xs">{config.icon}</span>
      {showText && (
        <span>{config.text}</span>
      )}
    </div>
  );
};

export default OrderStatus;