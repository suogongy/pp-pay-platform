import React, { useState, useEffect } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Separator } from '@/components/ui/separator';
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from '@/components/ui/tabs';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { ScrollArea } from '@/components/ui/scroll-area';
import {
  ArrowLeft,
  Copy,
  RefreshCw,
  AlertTriangle,
  CheckCircle,
  XCircle,
  Clock,
  DollarSign,
  Calendar,
  User,
  CreditCard,
  Smartphone,
  Globe,
  Shield,
  FileText,
} from 'lucide-react';
import { PaymentTransaction, PaymentStatus, PaymentRefund } from '@/types/payment';
import { paymentService } from '@/services/paymentService';
import { formatCurrency, formatDateTime } from '@/utils/formatters';
import { toast } from '@/hooks/use-toast';

interface PaymentDetailProps {
  transactionId: string;
  onBack?: () => void;
  onRefresh?: () => void;
}

export const PaymentDetail: React.FC<PaymentDetailProps> = ({
  transactionId,
  onBack,
  onRefresh,
}) => {
  const [payment, setPayment] = useState<PaymentTransaction | null>(null);
  const [refunds, setRefunds] = useState<PaymentRefund[]>([]);
  const [loading, setLoading] = useState(false);
  const [refundsLoading, setRefundsLoading] = useState(false);

  // 获取支付详情
  const fetchPaymentDetail = async () => {
    setLoading(true);
    try {
      const response = await paymentService.getPaymentDetail(transactionId);
      setPayment(response.data);
    } catch (error) {
      console.error('获取支付详情失败:', error);
      toast({
        title: '获取支付详情失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 获取退款记录
  const fetchRefunds = async () => {
    setRefundsLoading(true);
    try {
      const response = await paymentService.getPaymentRefunds(transactionId);
      setRefunds(response.data);
    } catch (error) {
      console.error('获取退款记录失败:', error);
      toast({
        title: '获取退款记录失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setRefundsLoading(false);
    }
  };

  // 复制到剪贴板
  const copyToClipboard = (text: string) => {
    navigator.clipboard.writeText(text).then(() => {
      toast({
        title: '复制成功',
        description: '已复制到剪贴板',
      });
    });
  };

  // 处理刷新
  const handleRefresh = () => {
    fetchPaymentDetail();
    fetchRefunds();
    if (onRefresh) {
      onRefresh();
    }
  };

  // 获取状态图标
  const getStatusIcon = (status: PaymentStatus) => {
    switch (status) {
      case PaymentStatus.SUCCESS:
        return <CheckCircle className="h-5 w-5 text-green-500" />;
      case PaymentStatus.FAILED:
        return <XCircle className="h-5 w-5 text-red-500" />;
      case PaymentStatus.PROCESSING:
        return <Clock className="h-5 w-5 text-blue-500" />;
      case PaymentStatus.CANCELLED:
        return <XCircle className="h-5 w-5 text-gray-500" />;
      default:
        return <Clock className="h-5 w-5 text-yellow-500" />;
    }
  };

  // 获取状态徽章
  const getStatusBadge = (status: PaymentStatus) => {
    const variants: Record<PaymentStatus, 'default' | 'secondary' | 'destructive' | 'outline'> = {
      PENDING: 'secondary',
      PROCESSING: 'default',
      SUCCESS: 'default',
      FAILED: 'destructive',
      CANCELLED: 'outline',
    };

    const labels: Record<PaymentStatus, string> = {
      PENDING: '待处理',
      PROCESSING: '处理中',
      SUCCESS: '成功',
      FAILED: '失败',
      CANCELLED: '已取消',
    };

    return (
      <Badge variant={variants[status]} className="flex items-center space-x-1">
        {getStatusIcon(status)}
        <span>{labels[status]}</span>
      </Badge>
    );
  };

  // 格式化支付方式
  const formatPaymentMethod = (method: string) => {
    const methods: Record<string, { label: string; icon: React.ReactNode }> = {
      WEB: {
        label: '网页支付',
        icon: <Globe className="h-4 w-4" />,
      },
      SCAN: {
        label: '扫码支付',
        icon: <Smartphone className="h-4 w-4" />,
      },
      DEBIT_CARD: {
        label: '借记卡',
        icon: <CreditCard className="h-4 w-4" />,
      },
      CREDIT_CARD: {
        label: '信用卡',
        icon: <CreditCard className="h-4 w-4" />,
      },
      QUICK_PASS: {
        label: '快捷支付',
        icon: <Smartphone className="h-4 w-4" />,
      },
    };

    const methodInfo = methods[method] || { label: method, icon: <CreditCard className="h-4 w-4" /> };

    return (
      <div className="flex items-center space-x-2">
        {methodInfo.icon}
        <span>{methodInfo.label}</span>
      </div>
    );
  };

  // 格式化退款状态
  const getRefundStatusBadge = (status: string) => {
    const variants: Record<string, 'default' | 'secondary' | 'destructive' | 'outline'> = {
      PENDING: 'secondary',
      PROCESSING: 'default',
      SUCCESS: 'default',
      FAILED: 'destructive',
      CANCELLED: 'outline',
    };

    const labels: Record<string, string> = {
      PENDING: '待处理',
      PROCESSING: '处理中',
      SUCCESS: '成功',
      FAILED: '失败',
      CANCELLED: '已取消',
    };

    return (
      <Badge variant={variants[status] || 'secondary'}>
        {labels[status] || status}
      </Badge>
    );
  };

  useEffect(() => {
    if (transactionId) {
      fetchPaymentDetail();
      fetchRefunds();
    }
  }, [transactionId]);

  if (loading) {
    return (
      <Card>
        <CardContent className="flex items-center justify-center py-12">
          <div className="flex items-center space-x-2">
            <RefreshCw className="h-4 w-4 animate-spin" />
            <span>加载中...</span>
          </div>
        </CardContent>
      </Card>
    );
  }

  if (!payment) {
    return (
      <Card>
        <CardContent className="flex items-center justify-center py-12">
          <div className="text-center">
            <AlertTriangle className="h-12 w-12 text-gray-400 mx-auto mb-4" />
            <p className="text-gray-500">支付记录不存在</p>
            <Button variant="outline" className="mt-4" onClick={onBack}>
              <ArrowLeft className="h-4 w-4 mr-2" />
              返回
            </Button>
          </div>
        </CardContent>
      </Card>
    );
  }

  return (
    <div className="space-y-6">
      {/* 头部操作栏 */}
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <div className="flex items-center space-x-4">
              <Button variant="outline" onClick={onBack}>
                <ArrowLeft className="h-4 w-4 mr-2" />
                返回
              </Button>
              <div>
                <CardTitle className="text-lg">支付详情</CardTitle>
                <p className="text-sm text-gray-500 mt-1">交易ID: {payment.transactionId}</p>
              </div>
            </div>
            <div className="flex items-center space-x-2">
              <Button variant="outline" onClick={handleRefresh}>
                <RefreshCw className="h-4 w-4 mr-2" />
                刷新
              </Button>
              <Button
                variant="outline"
                onClick={() => copyToClipboard(payment.transactionId)}
              >
                <Copy className="h-4 w-4 mr-2" />
                复制ID
              </Button>
            </div>
          </div>
        </CardHeader>
      </Card>

      {/* 基本信息卡片 */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        {/* 状态和金额 */}
        <Card>
          <CardHeader className="pb-3">
            <CardTitle className="text-base">交易状态</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <span className="text-sm text-gray-500">当前状态</span>
                {getStatusBadge(payment.status)}
              </div>
              <div className="flex items-center justify-between">
                <span className="text-sm text-gray-500">交易金额</span>
                <span className="font-semibold text-lg">
                  {formatCurrency(payment.amount, payment.currency)}
                </span>
              </div>
              {payment.actualAmount && (
                <div className="flex items-center justify-between">
                  <span className="text-sm text-gray-500">实际金额</span>
                  <span className="font-medium">
                    {formatCurrency(payment.actualAmount, payment.currency)}
                  </span>
                </div>
              )}
              {payment.feeAmount && payment.feeAmount > 0 && (
                <div className="flex items-center justify-between">
                  <span className="text-sm text-gray-500">手续费</span>
                  <span className="text-medium text-red-600">
                    -{formatCurrency(payment.feeAmount, payment.currency)}
                  </span>
                </div>
              )}
            </div>
          </CardContent>
        </Card>

        {/* 参与方信息 */}
        <Card>
          <CardHeader className="pb-3">
            <CardTitle className="text-base">参与方信息</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="space-y-3">
              <div className="flex items-center space-x-2">
                <User className="h-4 w-4 text-gray-400" />
                <span className="text-sm text-gray-500">商户ID:</span>
                <span className="font-mono text-sm">{payment.merchantId}</span>
              </div>
              {payment.customerId && (
                <div className="flex items-center space-x-2">
                  <User className="h-4 w-4 text-gray-400" />
                  <span className="text-sm text-gray-500">客户ID:</span>
                  <span className="font-mono text-sm">{payment.customerId}</span>
                </div>
              )}
              <div className="flex items-center space-x-2">
                <DollarSign className="h-4 w-4 text-gray-400" />
                <span className="text-sm text-gray-500">支付渠道:</span>
                <span>{payment.channelId}</span>
              </div>
              {payment.channelTransactionId && (
                <div className="flex items-center space-x-2">
                  <CreditCard className="h-4 w-4 text-gray-400" />
                  <span className="text-sm text-gray-500">渠道交易ID:</span>
                  <span className="font-mono text-xs">{payment.channelTransactionId}</span>
                </div>
              )}
            </div>
          </CardContent>
        </Card>

        {/* 时间信息 */}
        <Card>
          <CardHeader className="pb-3">
            <CardTitle className="text-base">时间信息</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="space-y-3">
              <div className="flex items-center space-x-2">
                <Calendar className="h-4 w-4 text-gray-400" />
                <span className="text-sm text-gray-500">创建时间:</span>
                <span className="text-sm">{formatDateTime(payment.createdAt)}</span>
              </div>
              <div className="flex items-center space-x-2">
                <Clock className="h-4 w-4 text-gray-400" />
                <span className="text-sm text-gray-500">更新时间:</span>
                <span className="text-sm">{formatDateTime(payment.updatedAt)}</span>
              </div>
              {payment.completedAt && (
                <div className="flex items-center space-x-2">
                  <CheckCircle className="h-4 w-4 text-gray-400" />
                  <span className="text-sm text-gray-500">完成时间:</span>
                  <span className="text-sm">{formatDateTime(payment.completedAt)}</span>
                </div>
              )}
              {payment.expiredAt && (
                <div className="flex items-center space-x-2">
                  <AlertTriangle className="h-4 w-4 text-gray-400" />
                  <span className="text-sm text-gray-500">过期时间:</span>
                  <span className="text-sm">{formatDateTime(payment.expiredAt)}</span>
                </div>
              )}
            </div>
          </CardContent>
        </Card>
      </div>

      {/* 详细信息标签页 */}
      <Card>
        <CardContent className="p-6">
          <Tabs defaultValue="basic" className="w-full">
            <TabsList className="grid w-full grid-cols-4">
              <TabsTrigger value="basic">基本信息</TabsTrigger>
              <TabsTrigger value="risk">风险信息</TabsTrigger>
              <TabsTrigger value="refunds">退款记录</TabsTrigger>
              <TabsTrigger value="logs">操作日志</TabsTrigger>
            </TabsList>

            <TabsContent value="basic" className="mt-6">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div className="space-y-4">
                  <h3 className="font-medium text-lg">订单信息</h3>
                  <div className="space-y-3">
                    <div className="flex justify-between">
                      <span className="text-gray-500">订单ID:</span>
                      <span className="font-mono">{payment.orderId}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">支付方式:</span>
                      <div>{formatPaymentMethod(payment.paymentMethod)}</div>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">货币类型:</span>
                      <span>{payment.currency}</span>
                    </div>
                  </div>
                </div>

                <div className="space-y-4">
                  <h3 className="font-medium text-lg">技术信息</h3>
                  <div className="space-y-3">
                    {payment.clientIp && (
                      <div className="flex justify-between">
                        <span className="text-gray-500">客户端IP:</span>
                        <span className="font-mono">{payment.clientIp}</span>
                      </div>
                    )}
                    {payment.userAgent && (
                      <div>
                        <span className="text-gray-500">用户代理:</span>
                        <p className="mt-1 text-sm break-all">{payment.userAgent}</p>
                      </div>
                    )}
                    {payment.deviceInfo && (
                      <div>
                        <span className="text-gray-500">设备信息:</span>
                        <p className="mt-1 text-sm break-all">{payment.deviceInfo}</p>
                      </div>
                    )}
                  </div>
                </div>

                {payment.failureReason && (
                  <div className="md:col-span-2">
                    <h3 className="font-medium text-lg text-red-600 mb-3">失败原因</h3>
                    <div className="p-3 bg-red-50 border border-red-200 rounded-lg">
                      <p className="text-red-800">{payment.failureReason}</p>
                    </div>
                  </div>
                )}

                {payment.metadata && (
                  <div className="md:col-span-2">
                    <h3 className="font-medium text-lg mb-3">扩展信息</h3>
                    <ScrollArea className="h-32 w-full border rounded-lg p-3">
                      <pre className="text-xs">{JSON.stringify(JSON.parse(payment.metadata), null, 2)}</pre>
                    </ScrollArea>
                  </div>
                )}
              </div>
            </TabsContent>

            <TabsContent value="risk" className="mt-6">
              <div className="space-y-4">
                {payment.riskScore !== null ? (
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                    <div className="space-y-4">
                      <h3 className="font-medium text-lg flex items-center space-x-2">
                        <Shield className="h-5 w-5" />
                        <span>风险评估</span>
                      </h3>
                      <div className="space-y-3">
                        <div className="flex justify-between items-center">
                          <span className="text-gray-500">风险评分:</span>
                          <div className="flex items-center space-x-2">
                            <div className={`w-3 h-3 rounded-full ${
                              payment.riskScore <= 30 ? 'bg-green-500' :
                              payment.riskScore <= 60 ? 'bg-yellow-500' :
                              payment.riskScore <= 80 ? 'bg-orange-500' : 'bg-red-500'
                            }`}></div>
                            <span className="font-semibold">{payment.riskScore}/100</span>
                          </div>
                        </div>
                        <div className="flex justify-between">
                          <span className="text-gray-500">风险等级:</span>
                          <span className={`font-medium ${
                            payment.riskScore <= 30 ? 'text-green-600' :
                            payment.riskScore <= 60 ? 'text-yellow-600' :
                            payment.riskScore <= 80 ? 'text-orange-600' : 'text-red-600'
                          }`}>
                            {payment.riskScore <= 30 ? '低风险' :
                             payment.riskScore <= 60 ? '中风险' :
                             payment.riskScore <= 80 ? '高风险' : '极高风险'}
                          </span>
                        </div>
                      </div>
                    </div>
                  </div>
                ) : (
                  <div className="text-center py-8">
                    <Shield className="h-12 w-12 text-gray-400 mx-auto mb-4" />
                    <p className="text-gray-500">暂无风险信息</p>
                  </div>
                )}
              </div>
            </TabsContent>

            <TabsContent value="refunds" className="mt-6">
              <div className="space-y-4">
                {refundsLoading ? (
                  <div className="flex items-center justify-center py-8">
                    <RefreshCw className="h-4 w-4 animate-spin mr-2" />
                    <span>加载中...</span>
                  </div>
                ) : refunds.length === 0 ? (
                  <div className="text-center py-8">
                    <DollarSign className="h-12 w-12 text-gray-400 mx-auto mb-4" />
                    <p className="text-gray-500">暂无退款记录</p>
                  </div>
                ) : (
                  <Table>
                    <TableHeader>
                      <TableRow>
                        <TableHead>退款ID</TableHead>
                        <TableHead>退款金额</TableHead>
                        <TableHead>退款原因</TableHead>
                        <TableHead>状态</TableHead>
                        <TableHead>创建时间</TableHead>
                        <TableHead>完成时间</TableHead>
                      </TableRow>
                    </TableHeader>
                    <TableBody>
                      {refunds.map((refund) => (
                        <TableRow key={refund.refundId}>
                          <TableCell className="font-mono text-sm">
                            {refund.refundId}
                          </TableCell>
                          <TableCell className="font-semibold">
                            {formatCurrency(refund.refundAmount, refund.refundCurrency)}
                          </TableCell>
                          <TableCell className="max-w-xs truncate">
                            {refund.refundReason || '-'}
                          </TableCell>
                          <TableCell>
                            {getRefundStatusBadge(refund.status)}
                          </TableCell>
                          <TableCell className="text-sm">
                            {formatDateTime(refund.createdAt)}
                          </TableCell>
                          <TableCell className="text-sm">
                            {refund.completedAt ? formatDateTime(refund.completedAt) : '-'}
                          </TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                )}
              </div>
            </TabsContent>

            <TabsContent value="logs" className="mt-6">
              <div className="text-center py-8">
                <FileText className="h-12 w-12 text-gray-400 mx-auto mb-4" />
                <p className="text-gray-500">操作日志功能开发中...</p>
              </div>
            </TabsContent>
          </Tabs>
        </CardContent>
      </Card>
    </div>
  );
};