'use client';

import React, { useState, useEffect } from 'react';
import { PaymentRequest, PaymentMethod } from '@/types/payment';

interface PaymentFormProps {
  orderId: string;
  amount: number;
  currency: string;
  subject: string;
  description?: string;
  onPaymentSuccess: (paymentId: string) => void;
  onPaymentError: (error: string) => void;
  onPaymentCancel: () => void;
}

export default function PaymentForm({
  orderId,
  amount,
  currency,
  subject,
  description,
  onPaymentSuccess,
  onPaymentError,
  onPaymentCancel
}: PaymentFormProps) {
  const [selectedMethod, setSelectedMethod] = useState<string>('alipay');
  const [loading, setLoading] = useState(false);
  const [paymentMethods, setPaymentMethods] = useState<PaymentMethod[]>([]);
  const [formData, setFormData] = useState({
    customerName: '',
    customerEmail: '',
    customerPhone: '',
    remark: ''
  });

  // 可用支付方式
  const availableMethods: PaymentMethod[] = [
    {
      id: 'alipay',
      name: '支付宝',
      type: 'alipay',
      icon: '/icons/alipay.svg',
      enabled: true,
      description: '使用支付宝扫码支付'
    },
    {
      id: 'wechat',
      name: '微信支付',
      type: 'wechat',
      icon: '/icons/wechat.svg',
      enabled: true,
      description: '使用微信扫码支付'
    },
    {
      id: 'bankcard',
      name: '银行卡',
      type: 'bankcard',
      icon: '/icons/bankcard.svg',
      enabled: true,
      description: '使用银行卡支付'
    }
  ];

  useEffect(() => {
    setPaymentMethods(availableMethods);
  }, []);

  // 处理支付方式选择
  const handleMethodSelect = (methodId: string) => {
    setSelectedMethod(methodId);
  };

  // 处理表单输入变化
  const handleInputChange = (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => {
    const { name, value } = e.target;
    setFormData(prev => ({
      ...prev,
      [name]: value
    }));
  };

  // 表单验证
  const validateForm = (): string | null => {
    if (!formData.customerName.trim()) {
      return '请输入付款人姓名';
    }
    if (!formData.customerEmail.trim()) {
      return '请输入邮箱地址';
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formData.customerEmail)) {
      return '请输入有效的邮箱地址';
    }
    if (!formData.customerPhone.trim()) {
      return '请输入手机号码';
    }
    if (!/^1[3-9]\d{9}$/.test(formData.customerPhone)) {
      return '请输入有效的手机号码';
    }
    return null;
  };

  // 提交支付
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    const validationError = validateForm();
    if (validationError) {
      onPaymentError(validationError);
      return;
    }

    setLoading(true);

    try {
      const paymentRequest: PaymentRequest = {
        orderId,
        amount,
        currency,
        subject,
        description,
        paymentMethod: selectedMethod,
        customerInfo: {
          name: formData.customerName,
          email: formData.customerEmail,
          phone: formData.customerPhone
        },
        returnUrl: `${window.location.origin}/payment/result`,
        notifyUrl: `${window.location.origin}/api/payment/notify`,
        remark: formData.remark,
        clientInfo: {
          userAgent: navigator.userAgent,
          ip: '', // 将由后端填充
          device: getDeviceType()
        }
      };

      const response = await fetch('/api/payment/create', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Requested-With': 'XMLHttpRequest'
        },
        body: JSON.stringify(paymentRequest)
      });

      const result = await response.json();

      if (result.success) {
        // 根据支付方式处理不同的支付流程
        const selectedPaymentMethod = paymentMethods.find(m => m.id === selectedMethod);

        if (selectedPaymentMethod?.type === 'alipay' || selectedPaymentMethod?.type === 'wechat') {
          // 跳转到支付页面
          if (result.data.paymentUrl) {
            window.location.href = result.data.paymentUrl;
          } else if (result.data.qrCode) {
            // 显示二维码
            showQRCode(result.data.qrCode, result.data.paymentId);
          } else {
            onPaymentError('支付数据异常');
          }
        } else if (selectedPaymentMethod?.type === 'bankcard') {
          // 显示银行卡支付表单
          showBankCardForm(result.data.paymentId);
        } else {
          onPaymentSuccess(result.data.paymentId);
        }
      } else {
        onPaymentError(result.message || '支付失败');
      }
    } catch (error) {
      console.error('Payment error:', error);
      onPaymentError('网络错误，请稍后重试');
    } finally {
      setLoading(false);
    }
  };

  // 显示二维码支付
  const showQRCode = (qrCode: string, paymentId: string) => {
    // 这里可以显示一个二维码模态框
    const qrWindow = window.open('', '_blank', 'width=400,height=500');
    if (qrWindow) {
      qrWindow.document.write(`
        <html>
          <head><title>扫码支付</title></head>
          <body style="text-align:center; padding:20px; font-family:Arial,sans-serif;">
            <h2>扫码支付</h2>
            <img src="${qrCode}" style="width:300px;height:300px;" />
            <p>请使用${selectedMethod === 'alipay' ? '支付宝' : '微信'}扫描上方二维码完成支付</p>
            <p>支付金额：¥${amount.toFixed(2)}</p>
            <button onclick="window.close()" style="padding:10px 20px; background:#007bff; color:white; border:none; border-radius:4px; cursor:pointer;">
              支付完成
            </button>
            <script>
              // 定期检查支付状态
              setInterval(async () => {
                try {
                  const response = await fetch('/api/payment/status/${paymentId}');
                  const result = await response.json();
                  if (result.success && result.data.status === 'COMPLETED') {
                    window.opener.onPaymentSuccess(paymentId);
                    window.close();
                  }
                } catch (error) {
                  console.error('Check payment status error:', error);
                }
              }, 3000);
            </script>
          </body>
        </html>
      `);
    }
  };

  // 显示银行卡支付表单
  const showBankCardForm = (paymentId: string) => {
    // 这里可以显示银行卡信息输入表单
    // 为了简化，我们直接跳转到一个示例页面
    window.location.href = `/payment/bankcard?paymentId=${paymentId}`;
  };

  // 获取设备类型
  const getDeviceType = (): string => {
    const ua = navigator.userAgent;
    if (/tablet|ipad|playbook|silk/i.test(ua)) {
      return 'tablet';
    }
    if (/mobile|iphone|ipod|android|blackberry|opera|mini|windows\sce|palm|smartphone|iemobile/i.test(ua)) {
      return 'mobile';
    }
    return 'desktop';
  };

  return (
    <div className="max-w-2xl mx-auto bg-white rounded-lg shadow-lg p-6">
      <div className="mb-6">
        <h2 className="text-2xl font-bold text-gray-900 mb-2">确认支付</h2>
        <div className="border-t border-gray-200 pt-4">
          <div className="flex justify-between items-center mb-2">
            <span className="text-gray-600">订单号：</span>
            <span className="font-medium">{orderId}</span>
          </div>
          <div className="flex justify-between items-center mb-2">
            <span className="text-gray-600">商品：</span>
            <span className="font-medium">{subject}</span>
          </div>
          {description && (
            <div className="flex justify-between items-center mb-2">
              <span className="text-gray-600">描述：</span>
              <span className="font-medium">{description}</span>
            </div>
          )}
          <div className="flex justify-between items-center text-lg font-bold text-red-600">
            <span>支付金额：</span>
            <span>¥{amount.toFixed(2)}</span>
          </div>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="space-y-6">
        {/* 付款人信息 */}
        <div className="border-t border-gray-200 pt-6">
          <h3 className="text-lg font-medium text-gray-900 mb-4">付款人信息</h3>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div>
              <label htmlFor="customerName" className="block text-sm font-medium text-gray-700 mb-1">
                姓名 *
              </label>
              <input
                type="text"
                id="customerName"
                name="customerName"
                value={formData.customerName}
                onChange={handleInputChange}
                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                placeholder="请输入您的姓名"
                required
              />
            </div>
            <div>
              <label htmlFor="customerPhone" className="block text-sm font-medium text-gray-700 mb-1">
                手机号 *
              </label>
              <input
                type="tel"
                id="customerPhone"
                name="customerPhone"
                value={formData.customerPhone}
                onChange={handleInputChange}
                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                placeholder="请输入手机号"
                required
              />
            </div>
            <div className="md:col-span-2">
              <label htmlFor="customerEmail" className="block text-sm font-medium text-gray-700 mb-1">
                邮箱 *
              </label>
              <input
                type="email"
                id="customerEmail"
                name="customerEmail"
                value={formData.customerEmail}
                onChange={handleInputChange}
                className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent"
                placeholder="请输入邮箱地址"
                required
              />
            </div>
          </div>
        </div>

        {/* 支付方式选择 */}
        <div className="border-t border-gray-200 pt-6">
          <h3 className="text-lg font-medium text-gray-900 mb-4">选择支付方式</h3>
          <div className="space-y-3">
            {paymentMethods.map((method) => (
              <label
                key={method.id}
                className={`
                  flex items-center p-4 border rounded-lg cursor-pointer transition-colors
                  ${selectedMethod === method.id
                    ? 'border-blue-500 bg-blue-50'
                    : 'border-gray-200 hover:border-gray-300'
                  }
                  ${!method.enabled ? 'opacity-50 cursor-not-allowed' : ''}
                `}
              >
                <input
                  type="radio"
                  name="paymentMethod"
                  value={method.id}
                  checked={selectedMethod === method.id}
                  onChange={() => handleMethodSelect(method.id)}
                  disabled={!method.enabled}
                  className="mr-4"
                />
                {method.icon && (
                  <img
                    src={method.icon}
                    alt={method.name}
                    className="w-8 h-8 mr-3"
                    onError={(e) => {
                      (e.target as HTMLImageElement).style.display = 'none';
                    }}
                  />
                )}
                <div className="flex-1">
                  <div className="font-medium text-gray-900">{method.name}</div>
                  <div className="text-sm text-gray-500">{method.description}</div>
                </div>
              </label>
            ))}
          </div>
        </div>

        {/* 备注 */}
        <div className="border-t border-gray-200 pt-6">
          <label htmlFor="remark" className="block text-sm font-medium text-gray-700 mb-1">
            备注
          </label>
          <textarea
            id="remark"
            name="remark"
            value={formData.remark}
            onChange={handleInputChange}
            rows={3}
            className="w-full px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500 focus:border-transparent"
            placeholder="选填：请输入备注信息"
          />
        </div>

        {/* 提交按钮 */}
        <div className="flex space-x-4 pt-6">
          <button
            type="button"
            onClick={onPaymentCancel}
            className="flex-1 px-4 py-3 border border-gray-300 text-gray-700 rounded-md hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-gray-500 focus:ring-offset-2 transition-colors"
          >
            取消
          </button>
          <button
            type="submit"
            disabled={loading}
            className="flex-1 px-4 py-3 bg-blue-600 text-white rounded-md hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
          >
            {loading ? '处理中...' : `确认支付 ¥${amount.toFixed(2)}`}
          </button>
        </div>
      </form>
    </div>
  );
}