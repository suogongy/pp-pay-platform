import React, { useState, useEffect } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Textarea } from '@/components/ui/textarea';
import {
  Alert,
  AlertDescription,
  AlertTitle,
} from '@/components/ui/alert';
import { Separator } from '@/components/ui/separator';
import { Badge } from '@/components/ui/badge';
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from '@/components/ui/tabs';
import { Switch } from '@/components/ui/switch';
import {
  PaymentMethod,
  PaymentChannel,
  CreatePaymentRequest,
  PaymentResponse,
} from '@/types/payment';
import { paymentService } from '@/services/paymentService';
import { merchantService } from '@/services/merchantService';
import { formatCurrency } from '@/utils/formatters';
import { toast } from '@/hooks/use-toast';
import {
  CreditCard,
  Smartphone,
  Globe,
  AlertCircle,
  CheckCircle2,
  Calculator,
  Settings,
  DollarSign,
  User,
  Package,
  Clock,
  Shield,
} from 'lucide-react';

interface PaymentFormProps {
  merchantId?: number;
  onSuccess?: (payment: PaymentResponse) => void;
  onCancel?: () => void;
}

export const PaymentForm: React.FC<PaymentFormProps> = ({
  merchantId,
  onSuccess,
  onCancel,
}) => {
  // 表单状态
  const [formData, setFormData] = useState<CreatePaymentRequest>({
    merchantId: merchantId || 0,
    orderId: '',
    merchantOrderId: '',
    amount: 0,
    currency: 'CNY',
    subject: '',
    description: '',
    customerInfo: {
      customerId: '',
      customerName: '',
      customerEmail: '',
      customerPhone: '',
    },
    paymentMethod: '',
    channelId: '',
    notifyUrl: '',
    returnUrl: '',
    expireTime: 30, // 30分钟
    metadata: {},
    riskControl: {
      enableRiskCheck: true,
      maxRiskScore: 80,
      require3DS: false,
    },
  });

  // UI状态
  const [loading, setLoading] = useState(false);
  const [previewMode, setPreviewMode] = useState(false);
  const [availableChannels, setAvailableChannels] = useState<PaymentChannel[]>([]);
  const [selectedChannel, setSelectedChannel] = useState<PaymentChannel | null>(null);
  const [calculatedFee, setCalculatedFee] = useState(0);
  const [estimatedActualAmount, setEstimatedActualAmount] = useState(0);
  const [errors, setErrors] = useState<Record<string, string>>({});

  // 支付方式配置
  const paymentMethods: PaymentMethod[] = [
    {
      code: 'WEB',
      name: '网页支付',
      icon: <Globe className="h-4 w-4" />,
      description: '适用于PC端网页支付',
    },
    {
      code: 'SCAN',
      name: '扫码支付',
      icon: <Smartphone className="h-4 w-4" />,
      description: '适用于二维码扫码支付',
    },
    {
      code: 'DEBIT_CARD',
      name: '借记卡支付',
      icon: <CreditCard className="h-4 w-4" />,
      description: '支持借记卡快速支付',
    },
    {
      code: 'CREDIT_CARD',
      name: '信用卡支付',
      icon: <CreditCard className="h-4 w-4" />,
      description: '支持信用卡支付',
    },
    {
      code: 'QUICK_PASS',
      name: '快捷支付',
      icon: <Smartphone className="h-4 w-4" />,
      description: '无需银行卡的快捷支付',
    },
  ];

  // 获取可用支付渠道
  const fetchAvailableChannels = async () => {
    if (!formData.merchantId || !formData.paymentMethod) {
      return;
    }

    try {
      const response = await paymentService.getAvailableChannels(
        formData.merchantId,
        formData.paymentMethod
      );
      setAvailableChannels(response.data);
    } catch (error) {
      console.error('获取支付渠道失败:', error);
      toast({
        title: '获取支付渠道失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    }
  };

  // 计算手续费和实际金额
  const calculateFees = () => {
    if (!selectedChannel || !formData.amount) {
      setCalculatedFee(0);
      setEstimatedActualAmount(formData.amount);
      return;
    }

    // 从渠道配置中获取费率信息
    const feeConfig = selectedChannel.feeConfig;
    let fee = 0;

    if (feeConfig) {
      // 按比例计算手续费
      if (feeConfig.rate) {
        fee = formData.amount * (feeConfig.rate / 100);
      }

      // 固定手续费
      if (feeConfig.fixedFee) {
        fee += feeConfig.fixedFee;
      }

      // 最低手续费
      if (feeConfig.minFee && fee < feeConfig.minFee) {
        fee = feeConfig.minFee;
      }

      // 最高手续费
      if (feeConfig.maxFee && fee > feeConfig.maxFee) {
        fee = feeConfig.maxFee;
      }
    }

    setCalculatedFee(fee);
    setEstimatedActualAmount(formData.amount + fee);
  };

  // 表单验证
  const validateForm = (): boolean => {
    const newErrors: Record<string, string> = {};

    if (!formData.orderId.trim()) {
      newErrors.orderId = '订单ID不能为空';
    }

    if (!formData.merchantOrderId.trim()) {
      newErrors.merchantOrderId = '商户订单ID不能为空';
    }

    if (!formData.amount || formData.amount <= 0) {
      newErrors.amount = '支付金额必须大于0';
    }

    if (formData.amount > 999999.99) {
      newErrors.amount = '支付金额不能超过999,999.99';
    }

    if (!formData.subject.trim()) {
      newErrors.subject = '订单标题不能为空';
    }

    if (!formData.paymentMethod) {
      newErrors.paymentMethod = '请选择支付方式';
    }

    if (!formData.channelId) {
      newErrors.channelId = '请选择支付渠道';
    }

    if (formData.notifyUrl && !isValidUrl(formData.notifyUrl)) {
      newErrors.notifyUrl = '异步通知地址格式不正确';
    }

    if (formData.returnUrl && !isValidUrl(formData.returnUrl)) {
      newErrors.returnUrl = '同步返回地址格式不正确';
    }

    if (formData.expireTime < 1 || formData.expireTime > 1440) {
      newErrors.expireTime = '订单过期时间必须在1-1440分钟之间';
    }

    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  // URL验证
  const isValidUrl = (url: string): boolean => {
    try {
      new URL(url);
      return true;
    } catch {
      return false;
    }
  };

  // 处理表单提交
  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();

    if (!validateForm()) {
      toast({
        title: '表单验证失败',
        description: '请检查表单中的错误项',
        variant: 'destructive',
      });
      return;
    }

    setLoading(true);
    try {
      const response = await paymentService.createPayment(formData);

      toast({
        title: '支付创建成功',
        description: `交易ID: ${response.data.transactionId}`,
      });

      if (onSuccess) {
        onSuccess(response.data);
      }
    } catch (error) {
      console.error('创建支付失败:', error);
      toast({
        title: '创建支付失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 处理支付方式变化
  const handlePaymentMethodChange = (method: string) => {
    setFormData(prev => ({ ...prev, paymentMethod: method, channelId: '' }));
    setSelectedChannel(null);
    setAvailableChannels([]);
  };

  // 处理渠道变化
  const handleChannelChange = (channelId: string) => {
    const channel = availableChannels.find(c => c.channelId === channelId);
    setSelectedChannel(channel || null);
    setFormData(prev => ({ ...prev, channelId }));
  };

  // 处理金额变化
  const handleAmountChange = (amount: string) => {
    const numAmount = parseFloat(amount) || 0;
    setFormData(prev => ({ ...prev, amount: numAmount }));
  };

  // 重置表单
  const handleReset = () => {
    setFormData({
      merchantId: merchantId || 0,
      orderId: '',
      merchantOrderId: '',
      amount: 0,
      currency: 'CNY',
      subject: '',
      description: '',
      customerInfo: {
        customerId: '',
        customerName: '',
        customerEmail: '',
        customerPhone: '',
      },
      paymentMethod: '',
      channelId: '',
      notifyUrl: '',
      returnUrl: '',
      expireTime: 30,
      metadata: {},
      riskControl: {
        enableRiskCheck: true,
        maxRiskScore: 80,
        require3DS: false,
      },
    });
    setSelectedChannel(null);
    setAvailableChannels([]);
    setCalculatedFee(0);
    setEstimatedActualAmount(0);
    setErrors({});
  };

  useEffect(() => {
    fetchAvailableChannels();
  }, [formData.merchantId, formData.paymentMethod]);

  useEffect(() => {
    calculateFees();
  }, [selectedChannel, formData.amount]);

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <span>创建支付订单</span>
            <div className="flex items-center space-x-2">
              <Button
                variant="outline"
                onClick={() => setPreviewMode(!previewMode)}
              >
                {previewMode ? '编辑' : '预览'}
              </Button>
              <Button variant="outline" onClick={handleReset}>
                重置
              </Button>
              {onCancel && (
                <Button variant="outline" onClick={onCancel}>
                  取消
                </Button>
              )}
            </div>
          </CardTitle>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit} className="space-y-6">
            <Tabs defaultValue="basic" className="w-full">
              <TabsList className="grid w-full grid-cols-4">
                <TabsTrigger value="basic">基本信息</TabsTrigger>
                <TabsTrigger value="customer">客户信息</TabsTrigger>
                <TabsTrigger value="payment">支付配置</TabsTrigger>
                <TabsTrigger value="advanced">高级设置</TabsTrigger>
              </TabsList>

              <TabsContent value="basic" className="space-y-6">
                {/* 商户和订单信息 */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div className="space-y-2">
                    <Label htmlFor="orderId">订单ID *</Label>
                    <Input
                      id="orderId"
                      value={formData.orderId}
                      onChange={(e) => setFormData(prev => ({ ...prev, orderId: e.target.value }))}
                      placeholder="系统生成的订单ID"
                      className={errors.orderId ? 'border-red-500' : ''}
                    />
                    {errors.orderId && (
                      <p className="text-sm text-red-600">{errors.orderId}</p>
                    )}
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="merchantOrderId">商户订单ID *</Label>
                    <Input
                      id="merchantOrderId"
                      value={formData.merchantOrderId}
                      onChange={(e) => setFormData(prev => ({ ...prev, merchantOrderId: e.target.value }))}
                      placeholder="商户系统的订单ID"
                      className={errors.merchantOrderId ? 'border-red-500' : ''}
                    />
                    {errors.merchantOrderId && (
                      <p className="text-sm text-red-600">{errors.merchantOrderId}</p>
                    )}
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="amount">支付金额 * (元)</Label>
                    <div className="relative">
                      <DollarSign className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-gray-400" />
                      <Input
                        id="amount"
                        type="number"
                        step="0.01"
                        min="0.01"
                        max="999999.99"
                        value={formData.amount || ''}
                        onChange={(e) => handleAmountChange(e.target.value)}
                        placeholder="0.00"
                        className={`pl-10 ${errors.amount ? 'border-red-500' : ''}`}
                      />
                    </div>
                    {errors.amount && (
                      <p className="text-sm text-red-600">{errors.amount}</p>
                    )}
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="currency">货币类型</Label>
                    <Select
                      value={formData.currency}
                      onValueChange={(value) => setFormData(prev => ({ ...prev, currency: value }))}
                    >
                      <SelectTrigger>
                        <SelectValue />
                      </SelectTrigger>
                      <SelectContent>
                        <SelectItem value="CNY">人民币 (CNY)</SelectItem>
                        <SelectItem value="USD">美元 (USD)</SelectItem>
                        <SelectItem value="EUR">欧元 (EUR)</SelectItem>
                        <SelectItem value="GBP">英镑 (GBP)</SelectItem>
                        <SelectItem value="JPY">日元 (JPY)</SelectItem>
                      </SelectContent>
                    </Select>
                  </div>

                  <div className="md:col-span-2 space-y-2">
                    <Label htmlFor="subject">订单标题 *</Label>
                    <Input
                      id="subject"
                      value={formData.subject}
                      onChange={(e) => setFormData(prev => ({ ...prev, subject: e.target.value }))}
                      placeholder="请输入订单标题"
                      className={errors.subject ? 'border-red-500' : ''}
                    />
                    {errors.subject && (
                      <p className="text-sm text-red-600">{errors.subject}</p>
                    )}
                  </div>

                  <div className="md:col-span-2 space-y-2">
                    <Label htmlFor="description">订单描述</Label>
                    <Textarea
                      id="description"
                      value={formData.description}
                      onChange={(e) => setFormData(prev => ({ ...prev, description: e.target.value }))}
                      placeholder="请输入订单描述信息"
                      rows={3}
                    />
                  </div>
                </div>

                {/* 费用预估 */}
                {calculatedFee > 0 && (
                  <Alert>
                    <Calculator className="h-4 w-4" />
                    <AlertTitle>费用预估</AlertTitle>
                    <AlertDescription>
                      <div className="space-y-1 mt-2">
                        <div className="flex justify-between">
                          <span>支付金额:</span>
                          <span>{formatCurrency(formData.amount, formData.currency)}</span>
                        </div>
                        <div className="flex justify-between">
                          <span>预估手续费:</span>
                          <span className="text-orange-600">{formatCurrency(calculatedFee, formData.currency)}</span>
                        </div>
                        <Separator />
                        <div className="flex justify-between font-semibold">
                          <span>预计实际扣款:</span>
                          <span>{formatCurrency(estimatedActualAmount, formData.currency)}</span>
                        </div>
                      </div>
                    </AlertDescription>
                  </Alert>
                )}
              </TabsContent>

              <TabsContent value="customer" className="space-y-6">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div className="space-y-2">
                    <Label htmlFor="customerId">客户ID</Label>
                    <Input
                      id="customerId"
                      value={formData.customerInfo?.customerId || ''}
                      onChange={(e) => setFormData(prev => ({
                        ...prev,
                        customerInfo: { ...prev.customerInfo!, customerId: e.target.value }
                      }))}
                      placeholder="客户唯一标识"
                    />
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="customerName">客户姓名</Label>
                    <Input
                      id="customerName"
                      value={formData.customerInfo?.customerName || ''}
                      onChange={(e) => setFormData(prev => ({
                        ...prev,
                        customerInfo: { ...prev.customerInfo!, customerName: e.target.value }
                      }))}
                      placeholder="客户姓名"
                    />
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="customerEmail">客户邮箱</Label>
                    <Input
                      id="customerEmail"
                      type="email"
                      value={formData.customerInfo?.customerEmail || ''}
                      onChange={(e) => setFormData(prev => ({
                        ...prev,
                        customerInfo: { ...prev.customerInfo!, customerEmail: e.target.value }
                      }))}
                      placeholder="customer@example.com"
                    />
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="customerPhone">客户手机</Label>
                    <Input
                      id="customerPhone"
                      value={formData.customerInfo?.customerPhone || ''}
                      onChange={(e) => setFormData(prev => ({
                        ...prev,
                        customerInfo: { ...prev.customerInfo!, customerPhone: e.target.value }
                      }))}
                      placeholder="13800138000"
                    />
                  </div>
                </div>
              </TabsContent>

              <TabsContent value="payment" className="space-y-6">
                {/* 支付方式选择 */}
                <div className="space-y-4">
                  <Label>支付方式 *</Label>
                  <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                    {paymentMethods.map((method) => (
                      <div
                        key={method.code}
                        className={`p-4 border rounded-lg cursor-pointer transition-colors ${
                          formData.paymentMethod === method.code
                            ? 'border-blue-500 bg-blue-50'
                            : 'border-gray-200 hover:border-gray-300'
                        } ${errors.paymentMethod ? 'border-red-500' : ''}`}
                        onClick={() => handlePaymentMethodChange(method.code)}
                      >
                        <div className="flex items-center space-x-3">
                          {method.icon}
                          <div>
                            <h3 className="font-medium">{method.name}</h3>
                            <p className="text-sm text-gray-500">{method.description}</p>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                  {errors.paymentMethod && (
                    <p className="text-sm text-red-600">{errors.paymentMethod}</p>
                  )}
                </div>

                {/* 支付渠道选择 */}
                {formData.paymentMethod && (
                  <div className="space-y-4">
                    <Label>支付渠道 *</Label>
                    <Select
                      value={formData.channelId}
                      onValueChange={handleChannelChange}
                      disabled={availableChannels.length === 0}
                    >
                      <SelectTrigger className={errors.channelId ? 'border-red-500' : ''}>
                        <SelectValue placeholder={availableChannels.length === 0 ? "加载中..." : "请选择支付渠道"} />
                      </SelectTrigger>
                      <SelectContent>
                        {availableChannels.map((channel) => (
                          <SelectItem key={channel.channelId} value={channel.channelId}>
                            <div className="flex items-center justify-between w-full">
                              <span>{channel.channelName}</span>
                              <Badge variant="outline" className="ml-2">
                                费率: {channel.feeConfig?.rate || 0}%
                              </Badge>
                            </div>
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                    {errors.channelId && (
                      <p className="text-sm text-red-600">{errors.channelId}</p>
                    )}

                    {selectedChannel && (
                      <Alert>
                        <CheckCircle2 className="h-4 w-4" />
                        <AlertTitle>已选择渠道</AlertTitle>
                        <AlertDescription>
                          <div className="mt-2 space-y-1">
                            <p>渠道名称: {selectedChannel.channelName}</p>
                            <p>渠道类型: {selectedChannel.channelType}</p>
                            {selectedChannel.feeConfig && (
                              <p>费率配置: {selectedChannel.feeConfig.rate}% + {selectedChannel.feeConfig.fixedFee || 0}元</p>
                            )}
                          </div>
                        </AlertDescription>
                      </Alert>
                    )}
                  </div>
                )}

                {/* 回调配置 */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div className="space-y-2">
                    <Label htmlFor="notifyUrl">异步通知地址</Label>
                    <Input
                      id="notifyUrl"
                      value={formData.notifyUrl}
                      onChange={(e) => setFormData(prev => ({ ...prev, notifyUrl: e.target.value }))}
                      placeholder="https://your-domain.com/payment/notify"
                      className={errors.notifyUrl ? 'border-red-500' : ''}
                    />
                    {errors.notifyUrl && (
                      <p className="text-sm text-red-600">{errors.notifyUrl}</p>
                    )}
                    <p className="text-xs text-gray-500">
                      用于接收支付结果异步通知的URL地址
                    </p>
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="returnUrl">同步返回地址</Label>
                    <Input
                      id="returnUrl"
                      value={formData.returnUrl}
                      onChange={(e) => setFormData(prev => ({ ...prev, returnUrl: e.target.value }))}
                      placeholder="https://your-domain.com/payment/return"
                      className={errors.returnUrl ? 'border-red-500' : ''}
                    />
                    {errors.returnUrl && (
                      <p className="text-sm text-red-600">{errors.returnUrl}</p>
                    )}
                    <p className="text-xs text-gray-500">
                      支付完成后用户浏览器跳转的URL地址
                    </p>
                  </div>

                  <div className="space-y-2">
                    <Label htmlFor="expireTime">订单过期时间 (分钟)</Label>
                    <Input
                      id="expireTime"
                      type="number"
                      min="1"
                      max="1440"
                      value={formData.expireTime}
                      onChange={(e) => setFormData(prev => ({ ...prev, expireTime: parseInt(e.target.value) || 30 }))}
                      className={errors.expireTime ? 'border-red-500' : ''}
                    />
                    {errors.expireTime && (
                      <p className="text-sm text-red-600">{errors.expireTime}</p>
                    )}
                    <p className="text-xs text-gray-500">
                      订单过期时间，超过此时间订单将自动失效
                    </p>
                  </div>
                </div>
              </TabsContent>

              <TabsContent value="advanced" className="space-y-6">
                {/* 风控设置 */}
                <div className="space-y-4">
                  <div className="flex items-center space-x-2">
                    <Shield className="h-5 w-5" />
                    <h3 className="text-lg font-medium">风控设置</h3>
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                    <div className="flex items-center justify-between">
                      <div className="space-y-0.5">
                        <Label>启用风控检查</Label>
                        <p className="text-xs text-gray-500">是否对该笔交易进行风控检查</p>
                      </div>
                      <Switch
                        checked={formData.riskControl?.enableRiskCheck}
                        onCheckedChange={(checked) => setFormData(prev => ({
                          ...prev,
                          riskControl: { ...prev.riskControl!, enableRiskCheck: checked }
                        }))}
                      />
                    </div>

                    <div className="space-y-2">
                      <Label htmlFor="maxRiskScore">最大风险评分</Label>
                      <Input
                        id="maxRiskScore"
                        type="number"
                        min="0"
                        max="100"
                        value={formData.riskControl?.maxRiskScore || 80}
                        onChange={(e) => setFormData(prev => ({
                          ...prev,
                          riskControl: { ...prev.riskControl!, maxRiskScore: parseInt(e.target.value) || 80 }
                        }))}
                      />
                      <p className="text-xs text-gray-500">
                        超过此评分的交易将被拒绝
                      </p>
                    </div>

                    <div className="flex items-center justify-between">
                      <div className="space-y-0.5">
                        <Label>要求3DS验证</Label>
                        <p className="text-xs text-gray-500">是否要求进行3DS安全验证</p>
                      </div>
                      <Switch
                        checked={formData.riskControl?.require3DS}
                        onCheckedChange={(checked) => setFormData(prev => ({
                          ...prev,
                          riskControl: { ...prev.riskControl!, require3DS: checked }
                        }))}
                      />
                    </div>
                  </div>
                </div>

                {/* 扩展参数 */}
                <div className="space-y-4">
                  <div className="flex items-center space-x-2">
                    <Settings className="h-5 w-5" />
                    <h3 className="text-lg font-medium">扩展参数</h3>
                  </div>
                  <p className="text-sm text-gray-500">
                    可以添加自定义的扩展参数，这些参数将在支付过程中透传
                  </p>
                  <Textarea
                    placeholder='{"key1": "value1", "key2": "value2"}'
                    rows={4}
                    onChange={(e) => {
                      try {
                        const metadata = JSON.parse(e.target.value);
                        setFormData(prev => ({ ...prev, metadata }));
                      } catch {
                        // 忽略JSON解析错误，用户可能还在输入
                      }
                    }}
                  />
                </div>
              </TabsContent>
            </Tabs>

            {/* 提交按钮 */}
            <div className="flex justify-end space-x-4 pt-6 border-t">
              <Button
                type="submit"
                disabled={loading || previewMode}
                className="min-w-[120px]"
              >
                {loading ? (
                  <>
                    <div className="animate-spin rounded-full h-4 w-4 border-b-2 border-white mr-2"></div>
                    创建中...
                  </>
                ) : (
                  '创建支付'
                )}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  );
};