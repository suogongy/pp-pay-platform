import React, { useState } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Badge } from '@/components/ui/badge';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog';
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from '@/components/ui/tabs';
import {
  Pagination,
  PaginationContent,
  PaginationEllipsis,
  PaginationItem,
  PaginationLink,
  PaginationNext,
  PaginationPrevious,
} from '@/components/ui/pagination';
import {
  ArrowLeft,
  Search,
  RefreshCw,
  DollarSign,
  AlertTriangle,
  CheckCircle,
  XCircle,
  Clock,
  CreditCard,
  Calendar,
  User,
  FileText,
  Plus,
  Eye,
} from 'lucide-react';
import { PaymentTransaction, PaymentRefund, RefundStatus } from '@/types/payment';
import { paymentService } from '@/services/paymentService';
import { formatCurrency, formatDateTime } from '@/utils/formatters';
import { toast } from '@/hooks/use-toast';

interface RefundManagementPageProps {
  merchantId?: number;
}

export const RefundManagementPage: React.FC<RefundManagementPageProps> = ({
  merchantId,
}) => {
  // 退款列表状态
  const [refunds, setRefunds] = useState<PaymentRefund[]>([]);
  const [loading, setLoading] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [total, setTotal] = useState(0);

  // 搜索和筛选状态
  const [searchTerm, setSearchTerm] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('all');
  const [dateRange, setDateRange] = useState({
    start: '',
    end: '',
  });

  // 创建退款对话框状态
  const [createDialogOpen, setCreateDialogOpen] = useState(false);
  const [originalTransaction, setOriginalTransaction] = useState<PaymentTransaction | null>(null);
  const [refundForm, setRefundForm] = useState({
    transactionId: '',
    refundAmount: 0,
    refundReason: '',
    refundType: 'PARTIAL',
    operatorId: '',
    operatorRemark: '',
  });

  // 详情对话框状态
  const [detailDialogOpen, setDetailDialogOpen] = useState(false);
  const [selectedRefund, setSelectedRefund] = useState<PaymentRefund | null>(null);

  const pageSize = 10;

  // 获取退款列表
  const fetchRefunds = async () => {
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

      if (dateRange.start) {
        params.startDate = dateRange.start;
      }

      if (dateRange.end) {
        params.endDate = dateRange.end;
      }

      const response = await paymentService.getRefunds(params);
      setRefunds(response.data);
      setTotal(response.total);
      setTotalPages(Math.ceil(response.total / pageSize));
    } catch (error) {
      console.error('获取退款列表失败:', error);
      toast({
        title: '获取退款列表失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 搜索原交易
  const searchOriginalTransaction = async (transactionId: string) => {
    try {
      const response = await paymentService.getPaymentDetail(transactionId);
      setOriginalTransaction(response.data);

      // 设置默认退款金额为原交易金额
      setRefundForm(prev => ({
        ...prev,
        refundAmount: response.data.amount,
      }));
    } catch (error) {
      console.error('查询原交易失败:', error);
      toast({
        title: '查询原交易失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
      setOriginalTransaction(null);
    }
  };

  // 创建退款
  const handleCreateRefund = async () => {
    if (!originalTransaction) {
      toast({
        title: '请先选择原交易',
        variant: 'destructive',
      });
      return;
    }

    if (refundForm.refundAmount <= 0) {
      toast({
        title: '退款金额必须大于0',
        variant: 'destructive',
      });
      return;
    }

    if (refundForm.refundAmount > originalTransaction.amount) {
      toast({
        title: '退款金额不能超过原交易金额',
        variant: 'destructive',
      });
      return;
    }

    if (!refundForm.refundReason.trim()) {
      toast({
        title: '请填写退款原因',
        variant: 'destructive',
      });
      return;
    }

    setLoading(true);
    try {
      const refundRequest = {
        originalTransactionId: originalTransaction.transactionId,
        refundAmount: refundForm.refundAmount,
        refundReason: refundForm.refundReason,
        refundType: refundForm.refundType,
        operatorId: refundForm.operatorId,
        operatorRemark: refundForm.operatorRemark,
      };

      await paymentService.createRefund(refundRequest);

      toast({
        title: '退款申请创建成功',
        description: '退款申请已提交，请等待处理',
      });

      // 重置表单并关闭对话框
      setRefundForm({
        transactionId: '',
        refundAmount: 0,
        refundReason: '',
        refundType: 'PARTIAL',
        operatorId: '',
        operatorRemark: '',
      });
      setOriginalTransaction(null);
      setCreateDialogOpen(false);

      // 刷新列表
      fetchRefunds();
    } catch (error) {
      console.error('创建退款失败:', error);
      toast({
        title: '创建退款失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 查看退款详情
  const handleViewRefund = (refund: PaymentRefund) => {
    setSelectedRefund(refund);
    setDetailDialogOpen(true);
  };

  // 获取状态徽章
  const getStatusBadge = (status: RefundStatus) => {
    const variants: Record<RefundStatus, 'default' | 'secondary' | 'destructive' | 'outline'> = {
      PENDING: 'secondary',
      PROCESSING: 'default',
      SUCCESS: 'default',
      FAILED: 'destructive',
      CANCELLED: 'outline',
    };

    const labels: Record<RefundStatus, string> = {
      PENDING: '待处理',
      PROCESSING: '处理中',
      SUCCESS: '成功',
      FAILED: '失败',
      CANCELLED: '已取消',
    };

    const icons: Record<RefundStatus, React.ReactNode> = {
      PENDING: <Clock className="h-3 w-3" />,
      PROCESSING: <RefreshCw className="h-3 w-3" />,
      SUCCESS: <CheckCircle className="h-3 w-3" />,
      FAILED: <XCircle className="h-3 w-3" />,
      CANCELLED: <XCircle className="h-3 w-3" />,
    };

    return (
      <Badge variant={variants[status]} className="flex items-center space-x-1">
        {icons[status]}
        <span>{labels[status]}</span>
      </Badge>
    );
  };

  // 重置筛选条件
  const handleResetFilters = () => {
    setSearchTerm('');
    setStatusFilter('all');
    setDateRange({ start: '', end: '' });
    setCurrentPage(1);
  };

  useEffect(() => {
    fetchRefunds();
  }, [currentPage, merchantId]);

  useEffect(() => {
    const timer = setTimeout(() => {
      setCurrentPage(1);
      fetchRefunds();
    }, 500);

    return () => clearTimeout(timer);
  }, [searchTerm, statusFilter, dateRange]);

  return (
    <div className="space-y-6">
      {/* 头部操作栏 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <span>退款管理</span>
            <div className="flex items-center space-x-2">
              <Button
                variant="outline"
                onClick={handleResetFilters}
                className="flex items-center space-x-1"
              >
                <RefreshCw className="h-4 w-4" />
                <span>重置</span>
              </Button>
              <Dialog open={createDialogOpen} onOpenChange={setCreateDialogOpen}>
                <DialogTrigger asChild>
                  <Button>
                    <Plus className="h-4 w-4 mr-2" />
                    创建退款
                  </Button>
                </DialogTrigger>
                <DialogContent className="max-w-2xl">
                  <DialogHeader>
                    <DialogTitle>创建退款申请</DialogTitle>
                    <DialogDescription>
                      填写退款信息，创建新的退款申请
                    </DialogDescription>
                  </DialogHeader>

                  <div className="space-y-6">
                    {/* 原交易信息 */}
                    <div className="space-y-4">
                      <Label>原交易信息</Label>
                      <div className="flex space-x-2">
                        <Input
                          placeholder="请输入原交易ID"
                          value={refundForm.transactionId}
                          onChange={(e) => {
                            setRefundForm(prev => ({ ...prev, transactionId: e.target.value }));
                            if (e.target.value) {
                              searchOriginalTransaction(e.target.value);
                            } else {
                              setOriginalTransaction(null);
                            }
                          }}
                        />
                        <Button
                          type="button"
                          variant="outline"
                          onClick={() => refundForm.transactionId && searchOriginalTransaction(refundForm.transactionId)}
                          disabled={!refundForm.transactionId}
                        >
                          搜索
                        </Button>
                      </div>

                      {originalTransaction && (
                        <div className="p-4 bg-blue-50 border border-blue-200 rounded-lg">
                          <h4 className="font-medium text-blue-800 mb-2">原交易信息</h4>
                          <div className="grid grid-cols-2 gap-4 text-sm">
                            <div>
                              <span className="text-gray-500">交易ID:</span>
                              <p className="font-mono">{originalTransaction.transactionId}</p>
                            </div>
                            <div>
                              <span className="text-gray-500">订单ID:</span>
                              <p className="font-mono">{originalTransaction.orderId}</p>
                            </div>
                            <div>
                              <span className="text-gray-500">交易金额:</span>
                              <p className="font-semibold">
                                {formatCurrency(originalTransaction.amount, originalTransaction.currency)}
                              </p>
                            </div>
                            <div>
                              <span className="text-gray-500">交易状态:</span>
                              <div>{getStatusBadge(originalTransaction.status as any)}</div>
                            </div>
                          </div>
                        </div>
                      )}
                    </div>

                    {/* 退款信息 */}
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                      <div className="space-y-2">
                        <Label htmlFor="refundAmount">退款金额 *</Label>
                        <Input
                          id="refundAmount"
                          type="number"
                          step="0.01"
                          min="0.01"
                          max={originalTransaction?.amount || 0}
                          value={refundForm.refundAmount || ''}
                          onChange={(e) => setRefundForm(prev => ({ ...prev, refundAmount: parseFloat(e.target.value) || 0 }))}
                          placeholder="0.00"
                        />
                        {originalTransaction && (
                          <p className="text-xs text-gray-500">
                            最大可退金额: {formatCurrency(originalTransaction.amount, originalTransaction.currency)}
                          </p>
                        )}
                      </div>

                      <div className="space-y-2">
                        <Label htmlFor="refundType">退款类型</Label>
                        <Select
                          value={refundForm.refundType}
                          onValueChange={(value) => setRefundForm(prev => ({ ...prev, refundType: value }))}
                        >
                          <SelectTrigger>
                            <SelectValue />
                          </SelectTrigger>
                          <SelectContent>
                            <SelectItem value="PARTIAL">部分退款</SelectItem>
                            <SelectItem value="FULL">全额退款</SelectItem>
                          </SelectContent>
                        </Select>
                      </div>

                      <div className="md:col-span-2 space-y-2">
                        <Label htmlFor="refundReason">退款原因 *</Label>
                        <Textarea
                          id="refundReason"
                          value={refundForm.refundReason}
                          onChange={(e) => setRefundForm(prev => ({ ...prev, refundReason: e.target.value }))}
                          placeholder="请详细描述退款原因"
                          rows={3}
                        />
                      </div>

                      <div className="space-y-2">
                        <Label htmlFor="operatorId">操作员ID</Label>
                        <Input
                          id="operatorId"
                          value={refundForm.operatorId}
                          onChange={(e) => setRefundForm(prev => ({ ...prev, operatorId: e.target.value }))}
                          placeholder="操作员ID"
                        />
                      </div>

                      <div className="space-y-2">
                        <Label htmlFor="operatorRemark">操作备注</Label>
                        <Textarea
                          id="operatorRemark"
                          value={refundForm.operatorRemark}
                          onChange={(e) => setRefundForm(prev => ({ ...prev, operatorRemark: e.target.value }))}
                          placeholder="操作备注信息"
                          rows={2}
                        />
                      </div>
                    </div>
                  </div>

                  <DialogFooter>
                    <Button variant="outline" onClick={() => setCreateDialogOpen(false)}>
                      取消
                    </Button>
                    <Button onClick={handleCreateRefund} disabled={loading || !originalTransaction}>
                      {loading ? '提交中...' : '创建退款'}
                    </Button>
                  </DialogFooter>
                </DialogContent>
              </Dialog>
            </div>
          </CardTitle>
        </CardHeader>
      </Card>

      {/* 搜索和筛选 */}
      <Card>
        <CardContent className="pt-6">
          <div className="flex flex-wrap gap-4 mb-6">
            <div className="flex-1 min-w-[200px]">
              <div className="relative">
                <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-gray-400" />
                <Input
                  placeholder="搜索退款ID、原交易ID..."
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
            <div className="flex items-center space-x-2">
              <Label>开始日期:</Label>
              <Input
                type="date"
                value={dateRange.start}
                onChange={(e) => setDateRange(prev => ({ ...prev, start: e.target.value }))}
                className="w-[150px]"
              />
            </div>
            <div className="flex items-center space-x-2">
              <Label>结束日期:</Label>
              <Input
                type="date"
                value={dateRange.end}
                onChange={(e) => setDateRange(prev => ({ ...prev, end: e.target.value }))}
                className="w-[150px]"
              />
            </div>
          </div>

          {/* 统计信息 */}
          <div className="mb-4 p-4 bg-gray-50 rounded-lg">
            <div className="flex items-center justify-between">
              <div className="text-sm text-gray-600">
                共 <span className="font-semibold text-gray-900">{total}</span> 条退款记录
              </div>
              <div className="flex items-center space-x-6 text-sm">
                <div className="flex items-center space-x-2">
                  <div className="w-3 h-3 bg-blue-500 rounded-full"></div>
                  <span>待处理: {refunds.filter(r => r.status === 'PENDING').length}</span>
                </div>
                <div className="flex items-center space-x-2">
                  <div className="w-3 h-3 bg-green-500 rounded-full"></div>
                  <span>成功: {refunds.filter(r => r.status === 'SUCCESS').length}</span>
                </div>
                <div className="flex items-center space-x-2">
                  <div className="w-3 h-3 bg-red-500 rounded-full"></div>
                  <span>失败: {refunds.filter(r => r.status === 'FAILED').length}</span>
                </div>
              </div>
            </div>
          </div>

          {/* 退款列表 */}
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>退款ID</TableHead>
                <TableHead>原交易ID</TableHead>
                <TableHead>退款金额</TableHead>
                <TableHead>退款原因</TableHead>
                <TableHead>状态</TableHead>
                <TableHead>创建时间</TableHead>
                <TableHead>完成时间</TableHead>
                <TableHead>操作</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {loading ? (
                <TableRow>
                  <TableCell colSpan={8} className="text-center py-8">
                    <div className="flex items-center justify-center space-x-2">
                      <RefreshCw className="h-4 w-4 animate-spin" />
                      <span>加载中...</span>
                    </div>
                  </TableCell>
                </TableRow>
              ) : refunds.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={8} className="text-center py-8">
                    <div className="text-gray-500">暂无退款记录</div>
                  </TableCell>
                </TableRow>
              ) : (
                refunds.map((refund) => (
                  <TableRow key={refund.refundId}>
                    <TableCell className="font-mono text-sm">
                      {refund.refundId}
                    </TableCell>
                    <TableCell className="font-mono text-sm">
                      {refund.originalTransactionId}
                    </TableCell>
                    <TableCell className="font-semibold">
                      {formatCurrency(refund.refundAmount, refund.refundCurrency)}
                    </TableCell>
                    <TableCell className="max-w-xs truncate">
                      {refund.refundReason || '-'}
                    </TableCell>
                    <TableCell>
                      {getStatusBadge(refund.status)}
                    </TableCell>
                    <TableCell className="text-sm">
                      {formatDateTime(refund.createdAt)}
                    </TableCell>
                    <TableCell className="text-sm">
                      {refund.completedAt ? formatDateTime(refund.completedAt) : '-'}
                    </TableCell>
                    <TableCell>
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => handleViewRefund(refund)}
                      >
                        <Eye className="h-4 w-4" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>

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

      {/* 退款详情对话框 */}
      <Dialog open={detailDialogOpen} onOpenChange={setDetailDialogOpen}>
        <DialogContent className="max-w-4xl max-h-[80vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>退款详情</DialogTitle>
          </DialogHeader>

          {selectedRefund && (
            <div className="space-y-6">
              {/* 基本信息 */}
              <div className="grid grid-cols-2 gap-6">
                <div>
                  <h3 className="font-medium text-lg mb-4">基本信息</h3>
                  <div className="space-y-3">
                    <div className="flex justify-between">
                      <span className="text-gray-500">退款ID:</span>
                      <span className="font-mono">{selectedRefund.refundId}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">原交易ID:</span>
                      <span className="font-mono">{selectedRefund.originalTransactionId}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">退款金额:</span>
                      <span className="font-semibold text-lg">
                        {formatCurrency(selectedRefund.refundAmount, selectedRefund.refundCurrency)}
                      </span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">退款类型:</span>
                      <span>{selectedRefund.refundType === 'FULL' ? '全额退款' : '部分退款'}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">退款状态:</span>
                      {getStatusBadge(selectedRefund.status)}
                    </div>
                  </div>
                </div>

                <div>
                  <h3 className="font-medium text-lg mb-4">时间信息</h3>
                  <div className="space-y-3">
                    <div className="flex justify-between">
                      <span className="text-gray-500">创建时间:</span>
                      <span>{formatDateTime(selectedRefund.createdAt)}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">完成时间:</span>
                      <span>{selectedRefund.completedAt ? formatDateTime(selectedRefund.completedAt) : '-'}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">处理耗时:</span>
                      <span>
                        {selectedRefund.completedAt
                          ? `${Math.round((new Date(selectedRefund.completedAt).getTime() - new Date(selectedRefund.createdAt).getTime()) / 1000 / 60)}分钟`
                          : '-'}
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              {/* 退款原因 */}
              <div>
                <h3 className="font-medium text-lg mb-4">退款原因</h3>
                <div className="p-4 bg-gray-50 rounded-lg">
                  <p>{selectedRefund.refundReason}</p>
                </div>
              </div>

              {/* 操作信息 */}
              {selectedRefund.operatorId && (
                <div>
                  <h3 className="font-medium text-lg mb-4">操作信息</h3>
                  <div className="grid grid-cols-2 gap-6">
                    <div>
                      <div className="space-y-3">
                        <div className="flex justify-between">
                          <span className="text-gray-500">操作员ID:</span>
                          <span>{selectedRefund.operatorId}</span>
                        </div>
                        <div className="flex justify-between">
                          <span className="text-gray-500">操作员类型:</span>
                          <span>{selectedRefund.operatorType || '-'}</span>
                        </div>
                      </div>
                    </div>
                    {selectedRefund.remark && (
                      <div>
                        <div className="space-y-3">
                          <div>
                            <span className="text-gray-500">操作备注:</span>
                            <p className="mt-1">{selectedRefund.remark}</p>
                          </div>
                        </div>
                      </div>
                    )}
                  </div>
                </div>
              )}

              {/* 失败原因 */}
              {selectedRefund.failureReason && (
                <div>
                  <h3 className="font-medium text-lg mb-4 text-red-600">失败原因</h3>
                  <div className="p-4 bg-red-50 border border-red-200 rounded-lg">
                    <p className="text-red-800">{selectedRefund.failureReason}</p>
                  </div>
                </div>
              )}

              {/* 渠道信息 */}
              {selectedRefund.channelRefundId && (
                <div>
                  <h3 className="font-medium text-lg mb-4">渠道信息</h3>
                  <div className="space-y-3">
                    <div className="flex justify-between">
                      <span className="text-gray-500">渠道退款ID:</span>
                      <span className="font-mono">{selectedRefund.channelRefundId}</span>
                    </div>
                    <div className="flex justify-between">
                      <span className="text-gray-500">渠道状态:</span>
                      <span>{selectedRefund.channelStatus || '-'}</span>
                    </div>
                  </div>
                </div>
              )}
            </div>
          )}

          <DialogFooter>
            <Button variant="outline" onClick={() => setDetailDialogOpen(false)}>
              关闭
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
};