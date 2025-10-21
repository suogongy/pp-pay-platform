import React, { useState } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Badge } from '@/components/ui/badge';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { PaymentTable } from '@/components/payments/PaymentTable';
import { PaymentDetail } from '@/components/payments/PaymentDetail';
import { PaymentForm } from '@/components/payments/PaymentForm';
import { PaymentStatistics } from '@/components/payments/PaymentStatistics';
import {
  Plus,
  Search,
  Filter,
  RefreshCw,
  ArrowLeft,
  CreditCard,
  BarChart3,
  List,
} from 'lucide-react';
import { PaymentTransaction } from '@/types/payment';
import { toast } from '@/hooks/use-toast';

type ViewMode = 'list' | 'detail' | 'create' | 'statistics';

interface PaymentManagementPageProps {
  merchantId?: number;
}

export const PaymentManagementPage: React.FC<PaymentManagementPageProps> = ({
  merchantId,
}) => {
  // 视图模式状态
  const [viewMode, setViewMode] = useState<ViewMode>('list');
  const [selectedPayment, setSelectedPayment] = useState<PaymentTransaction | null>(null);

  // 快速搜索状态
  const [quickSearch, setQuickSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('all');

  // 处理支付选择
  const handlePaymentSelect = (payment: PaymentTransaction) => {
    setSelectedPayment(payment);
    setViewMode('detail');
  };

  // 处理返回列表
  const handleBackToList = () => {
    setSelectedPayment(null);
    setViewMode('list');
  };

  // 处理创建支付成功
  const handlePaymentCreated = (payment: any) => {
    toast({
      title: '支付创建成功',
      description: `交易ID: ${payment.transactionId}`,
    });
    setViewMode('list');
  };

  // 处理刷新
  const handleRefresh = () => {
    // 触发表格刷新
    window.dispatchEvent(new CustomEvent('refresh-payments'));
  };

  // 快速搜索处理
  const handleQuickSearch = () => {
    if (quickSearch.trim()) {
      // 触发搜索
      window.dispatchEvent(new CustomEvent('search-payments', {
        detail: { searchTerm: quickSearch.trim() }
      }));
    }
  };

  // 渲染头部操作栏
  const renderHeader = () => {
    return (
      <div className="flex items-center justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold">支付管理</h1>
          <p className="text-gray-500 mt-1">
            {merchantId ? '商户支付管理' : '平台支付管理'}
          </p>
        </div>
        <div className="flex items-center space-x-4">
          {viewMode === 'list' && (
            <>
              <div className="flex items-center space-x-2">
                <div className="relative">
                  <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-gray-400" />
                  <Input
                    placeholder="快速搜索..."
                    value={quickSearch}
                    onChange={(e) => setQuickSearch(e.target.value)}
                    onKeyPress={(e) => e.key === 'Enter' && handleQuickSearch()}
                    className="pl-10 w-[250px]"
                  />
                </div>
                <Select value={statusFilter} onValueChange={setStatusFilter}>
                  <SelectTrigger className="w-[120px]">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="all">全部状态</SelectItem>
                    <SelectItem value="PENDING">待处理</SelectItem>
                    <SelectItem value="PROCESSING">处理中</SelectItem>
                    <SelectItem value="SUCCESS">成功</SelectItem>
                    <SelectItem value="FAILED">失败</SelectItem>
                    <SelectItem value="CANCELLED">已取消</SelectItem>
                  </SelectContent>
                </Select>
                <Button variant="outline" onClick={handleQuickSearch}>
                  <Filter className="h-4 w-4 mr-2" />
                  筛选
                </Button>
              </div>
              <Button onClick={() => setViewMode('statistics')}>
                <BarChart3 className="h-4 w-4 mr-2" />
                统计
              </Button>
              <Button onClick={() => setViewMode('create')}>
                <Plus className="h-4 w-4 mr-2" />
                创建支付
              </Button>
            </>
          )}
          {viewMode === 'detail' && (
            <Button variant="outline" onClick={handleBackToList}>
              <ArrowLeft className="h-4 w-4 mr-2" />
              返回列表
            </Button>
          )}
          {viewMode === 'create' && (
            <Button variant="outline" onClick={handleBackToList}>
              <ArrowLeft className="h-4 w-4 mr-2" />
              返回列表
            </Button>
          )}
          {viewMode === 'statistics' && (
            <Button variant="outline" onClick={handleBackToList}>
              <ArrowLeft className="h-4 w-4 mr-2" />
              返回列表
            </Button>
          )}
        </div>
      </div>
    );
  };

  // 渲染内容区域
  const renderContent = () => {
    switch (viewMode) {
      case 'detail':
        return (
          selectedPayment && (
            <PaymentDetail
              transactionId={selectedPayment.transactionId}
              onBack={handleBackToList}
              onRefresh={handleRefresh}
            />
          )
        );

      case 'create':
        return (
          <PaymentForm
            merchantId={merchantId}
            onSuccess={handlePaymentCreated}
            onCancel={handleBackToList}
          />
        );

      case 'statistics':
        return (
          <PaymentStatistics
            merchantId={merchantId}
            onTimeRangeChange={(range) => {
              console.log('Time range changed:', range);
            }}
          />
        );

      case 'list':
      default:
        return (
          <PaymentTable
            merchantId={merchantId}
            onPaymentSelect={handlePaymentSelect}
          />
        );
    }
  };

  return (
    <div className="space-y-6">
      {renderHeader()}
      {renderContent()}
    </div>
  );
};