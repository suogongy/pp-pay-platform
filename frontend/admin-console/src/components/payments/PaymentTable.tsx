import React, { useState, useEffect } from 'react';
import {
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationLink,
  PaginationNext,
  PaginationPrevious,
} from '@/components/ui/pagination';
import { Search, Filter, RefreshCw, Eye, Download } from 'lucide-react';
import { PaymentTransaction, PaymentStatus } from '@/types/payment';
import { paymentService } from '@/services/paymentService';
import { formatCurrency, formatDateTime } from '@/utils/formatters';
import { toast } from '@/hooks/use-toast';

interface PaymentTableProps {
  merchantId?: number;
  onPaymentSelect?: (payment: PaymentTransaction) => void;
}

export const PaymentTable: React.FC<PaymentTableProps> = ({
  merchantId,
  onPaymentSelect,
}) => {
  const [payments, setPayments] = useState<PaymentTransaction[]>([]);
  const [loading, setLoading] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [total, setTotal] = useState(0);

  // 搜索和筛选条件
  const [searchTerm, setSearchTerm] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('all');
  const [paymentMethodFilter, setPaymentMethodFilter] = useState<string>('all');
  const [dateRange, setDateRange] = useState({
    start: '',
    end: '',
  });

  const pageSize = 10;

  // 获取支付列表
  const fetchPayments = async () => {
    setLoading(true);
    try {
      const params: any = {
        page: currentPage,
        size: pageSize,
      };

      if (merchantId) {
        params.merchantId = merchantId;
      }

      if (searchTerm) {
        params.search = searchTerm;
      }

      if (statusFilter !== 'all') {
        params.status = statusFilter;
      }

      if (paymentMethodFilter !== 'all') {
        params.paymentMethod = paymentMethodFilter;
      }

      if (dateRange.start) {
        params.startDate = dateRange.start;
      }

      if (dateRange.end) {
        params.endDate = dateRange.end;
      }

      const response = await paymentService.getPayments(params);
      setPayments(response.data);
      setTotal(response.total);
      setTotalPages(Math.ceil(response.total / pageSize));
    } catch (error) {
      console.error('获取支付列表失败:', error);
      toast({
        title: '获取支付列表失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 刷新数据
  const handleRefresh = () => {
    fetchPayments();
  };

  // 重置筛选条件
  const handleResetFilters = () => {
    setSearchTerm('');
    setStatusFilter('all');
    setPaymentMethodFilter('all');
    setDateRange({ start: '', end: '' });
    setCurrentPage(1);
  };

  // 处理支付选择
  const handlePaymentSelect = (payment: PaymentTransaction) => {
    if (onPaymentSelect) {
      onPaymentSelect(payment);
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
      <Badge variant={variants[status]}>
        {labels[status]}
      </Badge>
    );
  };

  // 格式化支付方式
  const formatPaymentMethod = (method: string) => {
    const methods: Record<string, string> = {
      WEB: '网页支付',
      SCAN: '扫码支付',
      DEBIT_CARD: '借记卡',
      CREDIT_CARD: '信用卡',
      QUICK_PASS: '快捷支付',
    };
    return methods[method] || method;
  };

  // 导出数据
  const handleExport = async () => {
    try {
      const params: any = {};

      if (merchantId) {
        params.merchantId = merchantId;
      }

      if (statusFilter !== 'all') {
        params.status = statusFilter;
      }

      if (dateRange.start) {
        params.startDate = dateRange.start;
      }

      if (dateRange.end) {
        params.endDate = dateRange.end;
      }

      await paymentService.exportPayments(params);
      toast({
        title: '导出成功',
        description: '支付数据已导出',
      });
    } catch (error) {
      console.error('导出失败:', error);
      toast({
        title: '导出失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    }
  };

  useEffect(() => {
    fetchPayments();
  }, [currentPage, merchantId]);

  useEffect(() => {
    const timer = setTimeout(() => {
      setCurrentPage(1);
      fetchPayments();
    }, 500);

    return () => clearTimeout(timer);
  }, [searchTerm, statusFilter, paymentMethodFilter, dateRange]);

  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex items-center justify-between">
          <span>支付交易列表</span>
          <div className="flex items-center space-x-2">
            <Button
              variant="outline"
              size="sm"
              onClick={handleExport}
              className="flex items-center space-x-1"
            >
              <Download className="h-4 w-4" />
              <span>导出</span>
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={handleRefresh}
              disabled={loading}
              className="flex items-center space-x-1"
            >
              <RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />
              <span>刷新</span>
            </Button>
          </div>
        </CardTitle>
      </CardHeader>
      <CardContent>
        {/* 搜索和筛选 */}
        <div className="mb-6 space-y-4">
          {/* 第一行：搜索和状态筛选 */}
          <div className="flex flex-wrap gap-4">
            <div className="flex-1 min-w-[200px]">
              <div className="relative">
                <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-gray-400" />
                <Input
                  placeholder="搜索交易ID、订单ID、客户ID..."
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  className="pl-10"
                />
              </div>
            </div>
            <Select value={statusFilter} onValueChange={setStatusFilter}>
              <SelectTrigger className="w-[150px]">
                <SelectValue placeholder="状态筛选" />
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
            <Select value={paymentMethodFilter} onValueChange={setPaymentMethodFilter}>
              <SelectTrigger className="w-[150px]">
                <SelectValue placeholder="支付方式" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="all">全部方式</SelectItem>
                <SelectItem value="WEB">网页支付</SelectItem>
                <SelectItem value="SCAN">扫码支付</SelectItem>
                <SelectItem value="DEBIT_CARD">借记卡</SelectItem>
                <SelectItem value="CREDIT_CARD">信用卡</SelectItem>
                <SelectItem value="QUICK_PASS">快捷支付</SelectItem>
              </SelectContent>
            </Select>
            <Button variant="outline" onClick={handleResetFilters}>
              <Filter className="h-4 w-4 mr-2" />
              重置
            </Button>
          </div>

          {/* 第二行：日期范围 */}
          <div className="flex flex-wrap gap-4 items-center">
            <div className="flex items-center space-x-2">
              <label className="text-sm font-medium">开始日期:</label>
              <Input
                type="date"
                value={dateRange.start}
                onChange={(e) => setDateRange(prev => ({ ...prev, start: e.target.value }))}
                className="w-[150px]"
              />
            </div>
            <div className="flex items-center space-x-2">
              <label className="text-sm font-medium">结束日期:</label>
              <Input
                type="date"
                value={dateRange.end}
                onChange={(e) => setDateRange(prev => ({ ...prev, end: e.target.value }))}
                className="w-[150px]"
              />
            </div>
          </div>
        </div>

        {/* 统计信息 */}
        <div className="mb-4 p-4 bg-gray-50 rounded-lg">
          <div className="flex items-center justify-between">
            <div className="text-sm text-gray-600">
              共 <span className="font-semibold text-gray-900">{total}</span> 条记录
            </div>
            <div className="flex items-center space-x-6 text-sm">
              <div className="flex items-center space-x-2">
                <div className="w-3 h-3 bg-green-500 rounded-full"></div>
                <span>成功: {payments.filter(p => p.status === 'SUCCESS').length}</span>
              </div>
              <div className="flex items-center space-x-2">
                <div className="w-3 h-3 bg-yellow-500 rounded-full"></div>
                <span>处理中: {payments.filter(p => p.status === 'PROCESSING').length}</span>
              </div>
              <div className="flex items-center space-x-2">
                <div className="w-3 h-3 bg-red-500 rounded-full"></div>
                <span>失败: {payments.filter(p => p.status === 'FAILED').length}</span>
              </div>
            </div>
          </div>
        </div>

        {/* 表格 */}
        <TableContainer>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>交易ID</TableHead>
                <TableHead>订单ID</TableHead>
                <TableHead>商户ID</TableHead>
                <TableHead>客户ID</TableHead>
                <TableHead>金额</TableHead>
                <TableHead>支付方式</TableHead>
                <TableHead>渠道</TableHead>
                <TableHead>状态</TableHead>
                <TableHead>创建时间</TableHead>
                <TableHead>操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={10} className="text-center py-8">
                    <div className="flex items-center justify-center space-x-2">
                      <RefreshCw className="h-4 w-4 animate-spin" />
                      <span>加载中...</span>
                    </div>
                  </TableCell>
                </TableRow>
              ) : payments.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={10} className="text-center py-8">
                    <div className="text-gray-500">暂无数据</div>
                  </TableCell>
                </TableRow>
              ) : (
                payments.map((payment) => (
                  <TableRow
                    key={payment.transactionId}
                    className="cursor-pointer hover:bg-gray-50"
                    onClick={() => handlePaymentSelect(payment)}
                  >
                    <TableCell className="font-mono text-sm">
                      {payment.transactionId}
                    </TableCell>
                    <TableCell className="font-mono text-sm">
                      {payment.orderId}
                    </TableCell>
                    <TableCell>{payment.merchantId}</TableCell>
                    <TableCell className="font-mono text-sm">
                      {payment.customerId || '-'}
                    </TableCell>
                    <TableCell className="font-semibold">
                      {formatCurrency(payment.amount, payment.currency)}
                    </TableCell>
                    <TableCell>
                      {formatPaymentMethod(payment.paymentMethod)}
                    </TableCell>
                    <TableCell>{payment.channelId}</TableCell>
                    <TableCell>
                      {getStatusBadge(payment.status)}
                    </TableCell>
                    <TableCell className="text-sm">
                      {formatDateTime(payment.createdAt)}
                    </TableCell>
                    <TableCell>
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={(e) => {
                          e.stopPropagation();
                          handlePaymentSelect(payment);
                        }}
                      >
                        <Eye className="h-4 w-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </TableContainer>

        {/* 分页 */}
        {totalPages > 1 && (
          <div className="mt-6 flex justify-center">
            <Pagination>
              <PaginationContent>
                <PaginationItem>
                  <PaginationPrevious
                    onClick={() => setCurrentPage(Math.max(1, currentPage - 1))}
                    className={currentPage === 1 ? 'pointer-events-none opacity-50' : ''}
                  />
                </PaginationItem>

                {currentPage > 3 && (
                  <>
                    <PaginationItem>
                      <PaginationLink onClick={() => setCurrentPage(1)}>
                        1
                      </PaginationLink>
                    </PaginationItem>
                    {currentPage > 4 && (
                      <PaginationItem>
                        <PaginationEllipsis />
                      </PaginationItem>
                    )}
                  </>
                )}

                {[Math.max(1, currentPage - 2), Math.max(1, currentPage - 1), currentPage, Math.min(totalPages, currentPage + 1), Math.min(totalPages, currentPage + 2)]
                  .filter((page, index, array) => page > 0 && page <= totalPages && array.indexOf(page) === index)
                  .map((page) => (
                    <PaginationItem key={page}>
                      <PaginationLink
                        onClick={() => setCurrentPage(page)}
                        isActive={page === currentPage}
                      >
                        {page}
                      </PaginationLink>
                    </PaginationItem>
                  ))}

                {currentPage < totalPages - 2 && (
                  <>
                    {currentPage < totalPages - 3 && (
                      <PaginationItem>
                        <PaginationEllipsis />
                      </PaginationItem>
                    )}
                    <PaginationItem>
                      <PaginationLink onClick={() => setCurrentPage(totalPages)}>
                        {totalPages}
                      </PaginationLink>
                    </PaginationItem>
                  </>
                )}

                <PaginationItem>
                  <PaginationNext
                    onClick={() => setCurrentPage(Math.min(totalPages, currentPage + 1))}
                    className={currentPage === totalPages ? 'pointer-events-none opacity-50' : ''}
                  />
                </PaginationItem>
              </PaginationContent>
            </Pagination>
          </div>
        )}
      </CardContent>
    </Card>
  );
};