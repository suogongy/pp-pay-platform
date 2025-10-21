import React, { useState, useEffect } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Badge } from '@/components/ui/badge';
import {
  Tabs,
  TabsContent,
  TabsList,
  TabsTrigger,
} from '@/components/ui/tabs';
import {
  LineChart,
  Line,
  AreaChart,
  Area,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
} from 'recharts';
import {
  TrendingUp,
  TrendingDown,
  DollarSign,
  CreditCard,
  Users,
  AlertTriangle,
  Calendar,
  RefreshCw,
  Download,
  Filter,
} from 'lucide-react';
import { paymentService } from '@/services/paymentService';
import { formatCurrency, formatDateTime } from '@/utils/formatters';
import { toast } from '@/hooks/use-toast';

interface PaymentStatisticsProps {
  merchantId?: number;
  timeRange?: 'today' | 'week' | 'month' | 'quarter' | 'year';
  onTimeRangeChange?: (range: string) => void;
}

interface StatisticsData {
  overview: {
    totalTransactions: number;
    totalAmount: number;
    successRate: number;
    averageAmount: number;
    todayTransactions: number;
    todayAmount: number;
    comparedToYesterday: {
      transactionChange: number;
      amountChange: number;
    };
  };
  trends: Array<{
    date: string;
    transactions: number;
    amount: number;
    successRate: number;
  }>;
  channelStats: Array<{
    channelId: string;
    channelName: string;
    transactions: number;
    amount: number;
    successRate: number;
    averageAmount: number;
  }>;
  methodStats: Array<{
    method: string;
    methodName: string;
    transactions: number;
    amount: number;
    percentage: number;
  }>;
  hourlyStats: Array<{
    hour: number;
    transactions: number;
    amount: number;
  }>;
  riskStats: {
    totalAssessments: number;
    averageRiskScore: number;
    highRiskTransactions: number;
    blockedTransactions: number;
  };
}

export const PaymentStatistics: React.FC<PaymentStatisticsProps> = ({
  merchantId,
  timeRange = 'today',
  onTimeRangeChange,
}) => {
  const [statistics, setStatistics] = useState<StatisticsData | null>(null);
  const [loading, setLoading] = useState(false);
  const [selectedTimeRange, setSelectedTimeRange] = useState(timeRange);

  // 时间范围选项
  const timeRangeOptions = [
    { value: 'today', label: '今天' },
    { value: 'week', label: '本周' },
    { value: 'month', label: '本月' },
    { value: 'quarter', label: '本季度' },
    { value: 'year', label: '今年' },
  ];

  // 图表颜色配置
  const colors = {
    primary: '#3b82f6',
    success: '#10b981',
    warning: '#f59e0b',
    danger: '#ef4444',
    purple: '#8b5cf6',
    pink: '#ec4899',
  };

  const pieColors = [colors.primary, colors.success, colors.warning, colors.purple, colors.pink];

  // 获取统计数据
  const fetchStatistics = async () => {
    setLoading(true);
    try {
      const params: any = {
        timeRange: selectedTimeRange,
      };

      if (merchantId) {
        params.merchantId = merchantId;
      }

      const response = await paymentService.getStatistics(params);
      setStatistics(response.data);
    } catch (error) {
      console.error('获取统计数据失败:', error);
      toast({
        title: '获取统计数据失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 导出统计数据
  const handleExport = async () => {
    try {
      const params: any = {
        timeRange: selectedTimeRange,
        format: 'excel',
      };

      if (merchantId) {
        params.merchantId = merchantId;
      }

      await paymentService.exportStatistics(params);
      toast({
        title: '导出成功',
        description: '统计数据已导出',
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

  // 处理时间范围变化
  const handleTimeRangeChange = (range: string) => {
    setSelectedTimeRange(range);
    if (onTimeRangeChange) {
      onTimeRangeChange(range);
    }
  };

  // 格式化数字
  const formatNumber = (num: number): string => {
    if (num >= 1000000) {
      return (num / 1000000).toFixed(1) + 'M';
    } else if (num >= 1000) {
      return (num / 1000).toFixed(1) + 'K';
    }
    return num.toString();
  };

  // 格式化百分比
  const formatPercentage = (num: number): string => {
    return (num * 100).toFixed(1) + '%';
  };

  // 获取变化指示器
  const getChangeIndicator = (change: number) => {
    if (change > 0) {
      return (
        <div className="flex items-center text-green-600">
          <TrendingUp className="h-4 w-4 mr-1" />
          <span>+{formatPercentage(change)}</span>
        </div>
      );
    } else if (change < 0) {
      return (
        <div className="flex items-center text-red-600">
          <TrendingDown className="h-4 w-4 mr-1" />
          <span>{formatPercentage(change)}</span>
        </div>
      );
    } else {
      return (
        <div className="flex items-center text-gray-500">
          <span>持平</span>
        </div>
      );
    }
  };

  useEffect(() => {
    fetchStatistics();
  }, [selectedTimeRange, merchantId]);

  if (loading) {
    return (
      <Card>
        <CardContent className="flex items-center justify-center py-12">
          <div className="flex items-center space-x-2">
            <RefreshCw className="h-4 w-4 animate-spin" />
            <span>加载统计数据中...</span>
          </div>
        </CardContent>
      </Card>
    );
  }

  if (!statistics) {
    return (
      <Card>
        <CardContent className="flex items-center justify-center py-12">
          <div className="text-center">
            <AlertTriangle className="h-12 w-12 text-gray-400 mx-auto mb-4" />
            <p className="text-gray-500">暂无统计数据</p>
          </div>
        </CardContent>
      </Card>
    );
  }

  return (
    <div className="space-y-6">
      {/* 头部控制栏 */}
      <Card>
        <CardHeader>
          <div className="flex items-center justify-between">
            <CardTitle className="flex items-center space-x-2">
              <Calendar className="h-5 w-5" />
              <span>支付统计</span>
            </CardTitle>
            <div className="flex items-center space-x-4">
              <Select value={selectedTimeRange} onValueChange={handleTimeRangeChange}>
                <SelectTrigger className="w-[120px]">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {timeRangeOptions.map((option) => (
                    <SelectItem key={option.value} value={option.value}>
                      {option.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              <Button variant="outline" onClick={handleExport}>
                <Download className="h-4 w-4 mr-2" />
                导出
              </Button>
              <Button variant="outline" onClick={fetchStatistics}>
                <RefreshCw className="h-4 w-4 mr-2" />
                刷新
              </Button>
            </div>
          </div>
        </CardHeader>
      </Card>

      {/* 概览统计卡片 */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">总交易数</CardTitle>
            <CreditCard className="h-4 w-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{formatNumber(statistics.overview.totalTransactions)}</div>
            <div className="flex items-center text-xs text-muted-foreground mt-1">
              今日: {statistics.overview.todayTransactions}
              {getChangeIndicator(statistics.overview.comparedToYesterday.transactionChange)}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">总交易金额</CardTitle>
            <DollarSign className="h-4 w-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">
              {formatCurrency(statistics.overview.totalAmount, 'CNY')}
            </div>
            <div className="flex items-center text-xs text-muted-foreground mt-1">
              今日: {formatCurrency(statistics.overview.todayAmount, 'CNY')}
              {getChangeIndicator(statistics.overview.comparedToYesterday.amountChange)}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">成功率</CardTitle>
            <TrendingUp className="h-4 w-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{formatPercentage(statistics.overview.successRate)}</div>
            <div className="flex items-center text-xs text-muted-foreground mt-1">
              平均金额: {formatCurrency(statistics.overview.averageAmount, 'CNY')}
            </div>
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">风险评分</CardTitle>
            <AlertTriangle className="h-4 w-4 text-muted-foreground" />
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">
              {statistics.riskStats.averageRiskScore.toFixed(0)}
            </div>
            <div className="flex items-center text-xs text-muted-foreground mt-1">
              高风险: {statistics.riskStats.highRiskTransactions}
              拦截: {statistics.riskStats.blockedTransactions}
            </div>
          </CardContent>
        </Card>
      </div>

      {/* 详细统计图表 */}
      <Card>
        <CardContent className="p-6">
          <Tabs defaultValue="trends" className="w-full">
            <TabsList className="grid w-full grid-cols-5">
              <TabsTrigger value="trends">交易趋势</TabsTrigger>
              <TabsTrigger value="channels">渠道分析</TabsTrigger>
              <TabsTrigger value="methods">支付方式</TabsTrigger>
              <TabsTrigger value="hourly">小时分布</TabsTrigger>
              <TabsTrigger value="risk">风险分析</TabsTrigger>
            </TabsList>

            <TabsContent value="trends" className="mt-6">
              <div className="space-y-6">
                <h3 className="text-lg font-medium">交易趋势分析</h3>
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                  <div>
                    <h4 className="text-sm font-medium mb-4">交易数量趋势</h4>
                    <ResponsiveContainer width="100%" height={300}>
                      <AreaChart data={statistics.trends}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="date" />
                        <YAxis />
                        <Tooltip formatter={(value, name) => [value, '交易数']} />
                        <Area
                          type="monotone"
                          dataKey="transactions"
                          stroke={colors.primary}
                          fill={colors.primary}
                          fillOpacity={0.3}
                        />
                      </AreaChart>
                    </ResponsiveContainer>
                  </div>
                  <div>
                    <h4 className="text-sm font-medium mb-4">交易金额趋势</h4>
                    <ResponsiveContainer width="100%" height={300}>
                      <LineChart data={statistics.trends}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="date" />
                        <YAxis />
                        <Tooltip formatter={(value) => [formatCurrency(Number(value), 'CNY'), '交易金额']} />
                        <Line
                          type="monotone"
                          dataKey="amount"
                          stroke={colors.success}
                          strokeWidth={2}
                        />
                      </LineChart>
                    </ResponsiveContainer>
                  </div>
                </div>
              </div>
            </TabsContent>

            <TabsContent value="channels" className="mt-6">
              <div className="space-y-6">
                <h3 className="text-lg font-medium">支付渠道分析</h3>
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                  <div>
                    <h4 className="text-sm font-medium mb-4">渠道交易量对比</h4>
                    <ResponsiveContainer width="100%" height={300}>
                      <BarChart data={statistics.channelStats}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="channelName" />
                        <YAxis />
                        <Tooltip />
                        <Legend />
                        <Bar dataKey="transactions" fill={colors.primary} name="交易数" />
                        <Bar dataKey="amount" fill={colors.success} name="交易金额" />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                  <div>
                    <h4 className="text-sm font-medium mb-4">渠道成功率对比</h4>
                    <ResponsiveContainer width="100%" height={300}>
                      <BarChart data={statistics.channelStats}>
                        <CartesianGrid strokeDasharray="3 3" />
                        <XAxis dataKey="channelName" />
                        <YAxis domain={[0, 100]} />
                        <Tooltip formatter={(value) => [formatPercentage(Number(value)), '成功率']} />
                        <Bar dataKey="successRate" fill={colors.warning} name="成功率" />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </div>
                <div className="mt-6">
                  <h4 className="text-sm font-medium mb-4">渠道详细数据</h4>
                  <div className="overflow-x-auto">
                    <table className="w-full text-sm">
                      <thead>
                        <tr className="border-b">
                          <th className="text-left p-2">渠道名称</th>
                          <th className="text-right p-2">交易数</th>
                          <th className="text-right p-2">交易金额</th>
                          <th className="text-right p-2">平均金额</th>
                          <th className="text-right p-2">成功率</th>
                        </tr>
                      </thead>
                      <tbody>
                        {statistics.channelStats.map((channel) => (
                          <tr key={channel.channelId} className="border-b">
                            <td className="p-2">{channel.channelName}</td>
                            <td className="text-right p-2">{channel.transactions}</td>
                            <td className="text-right p-2">
                              {formatCurrency(channel.amount, 'CNY')}
                            </td>
                            <td className="text-right p-2">
                              {formatCurrency(channel.averageAmount, 'CNY')}
                            </td>
                            <td className="text-right p-2">
                              <Badge
                                variant={channel.successRate >= 0.95 ? 'default' : 'destructive'}
                              >
                                {formatPercentage(channel.successRate)}
                              </Badge>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              </div>
            </TabsContent>

            <TabsContent value="methods" className="mt-6">
              <div className="space-y-6">
                <h3 className="text-lg font-medium">支付方式分布</h3>
                <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                  <div>
                    <h4 className="text-sm font-medium mb-4">支付方式占比</h4>
                    <ResponsiveContainer width="100%" height={300}>
                      <PieChart>
                        <Pie
                          data={statistics.methodStats}
                          cx="50%"
                          cy="50%"
                          labelLine={false}
                          label={({ methodName, percentage }) => `${methodName} ${formatPercentage(percentage)}`}
                          outerRadius={80}
                          fill="#8884d8"
                          dataKey="transactions"
                        >
                          {statistics.methodStats.map((entry, index) => (
                            <Cell key={`cell-${index}`} fill={pieColors[index % pieColors.length]} />
                          ))}
                        </Pie>
                        <Tooltip />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                  <div>
                    <h4 className="text-sm font-medium mb-4">支付方式详细统计</h4>
                    <div className="space-y-3">
                      {statistics.methodStats.map((method, index) => (
                        <div key={method.method} className="flex items-center justify-between p-3 border rounded-lg">
                          <div className="flex items-center space-x-3">
                            <div
                              className="w-3 h-3 rounded-full"
                              style={{ backgroundColor: pieColors[index % pieColors.length] }}
                            ></div>
                            <span className="font-medium">{method.methodName}</span>
                          </div>
                          <div className="text-right">
                            <div className="font-semibold">{method.transactions} 笔</div>
                            <div className="text-sm text-gray-500">
                              {formatCurrency(method.amount, 'CNY')}
                            </div>
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>
                </div>
              </div>
            </TabsContent>

            <TabsContent value="hourly" className="mt-6">
              <div className="space-y-6">
                <h3 className="text-lg font-medium">小时分布分析</h3>
                <ResponsiveContainer width="100%" height={400}>
                  <BarChart data={statistics.hourlyStats}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="hour" />
                    <YAxis yAxisId="left" orientation="left" />
                    <YAxis yAxisId="right" orientation="right" />
                    <Tooltip />
                    <Legend />
                    <Bar
                      yAxisId="left"
                      dataKey="transactions"
                      fill={colors.primary}
                      name="交易数量"
                    />
                    <Bar
                      yAxisId="right"
                      dataKey="amount"
                      fill={colors.success}
                      name="交易金额"
                    />
                  </BarChart>
                </ResponsiveContainer>
                <div className="mt-4 text-sm text-gray-500">
                  <p>显示24小时内的交易分布情况，有助于分析用户的活跃时间段</p>
                </div>
              </div>
            </TabsContent>

            <TabsContent value="risk" className="mt-6">
              <div className="space-y-6">
                <h3 className="text-lg font-medium">风险分析</h3>
                <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
                  <Card>
                    <CardContent className="p-4">
                      <div className="text-center">
                        <div className="text-2xl font-bold text-blue-600">
                          {statistics.riskStats.totalAssessments}
                        </div>
                        <div className="text-sm text-gray-500">总评估次数</div>
                      </div>
                    </CardContent>
                  </Card>
                  <Card>
                    <CardContent className="p-4">
                      <div className="text-center">
                        <div className="text-2xl font-bold text-orange-600">
                          {statistics.riskStats.averageRiskScore.toFixed(0)}
                        </div>
                        <div className="text-sm text-gray-500">平均风险评分</div>
                      </div>
                    </CardContent>
                  </Card>
                  <Card>
                    <CardContent className="p-4">
                      <div className="text-center">
                        <div className="text-2xl font-bold text-red-600">
                          {statistics.riskStats.highRiskTransactions}
                        </div>
                        <div className="text-sm text-gray-500">高风险交易</div>
                      </div>
                    </CardContent>
                  </Card>
                  <Card>
                    <CardContent className="p-4">
                      <div className="text-center">
                        <div className="text-2xl font-bold text-purple-600">
                          {statistics.riskStats.blockedTransactions}
                        </div>
                        <div className="text-sm text-gray-500">拦截交易</div>
                      </div>
                    </CardContent>
                  </Card>
                </div>
                <div className="mt-6 p-4 bg-blue-50 border border-blue-200 rounded-lg">
                  <div className="flex items-start space-x-2">
                    <AlertTriangle className="h-5 w-5 text-blue-600 mt-0.5" />
                    <div>
                      <h4 className="font-medium text-blue-800">风控提示</h4>
                      <p className="text-sm text-blue-700 mt-1">
                        当前风险控制系统运行正常，已成功拦截 {statistics.riskStats.blockedTransactions} 笔高风险交易，
                        有效降低了平台的交易风险。
                      </p>
                    </div>
                  </div>
                </div>
              </div>
            </TabsContent>
          </Tabs>
        </CardContent>
      </Card>
    </div>
  );
};