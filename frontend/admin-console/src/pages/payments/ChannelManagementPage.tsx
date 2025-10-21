import React, { useState, useEffect } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Switch } from '@/components/ui/switch';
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
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import {
  Plus,
  Edit,
  Trash2,
  Search,
  RefreshCw,
  Settings,
  CreditCard,
  Smartphone,
  Globe,
  AlertTriangle,
  CheckCircle,
  XCircle,
  Clock,
} from 'lucide-react';
import { PaymentChannel, ChannelType, ChannelStatus } from '@/types/payment';
import { paymentService } from '@/services/paymentService';
import { formatCurrency } from '@/utils/formatters';
import { toast } from '@/hooks/use-toast';

export const ChannelManagementPage: React.FC = () => {
  // 渠道列表状态
  const [channels, setChannels] = useState<PaymentChannel[]>([]);
  const [loading, setLoading] = useState(false);

  // 对话框状态
  const [createDialogOpen, setCreateDialogOpen] = useState(false);
  const [editDialogOpen, setEditDialogOpen] = useState(false);
  const [selectedChannel, setSelectedChannel] = useState<PaymentChannel | null>(null);

  // 表单状态
  const [channelForm, setChannelForm] = useState({
    channelId: '',
    channelName: '',
    channelType: 'ALIPAY',
    status: 'ACTIVE',
    priority: 100,
    supportedMethods: [] as string[],
    feeConfig: {
      rate: 0.006,
      fixedFee: 0.00,
      minFee: 0.00,
      maxFee: 0.00,
    },
    configData: {},
    routingRules: {},
    dailyQuota: 999999999.99,
    singleQuota: 999999999.99,
  });

  // 搜索状态
  const [searchTerm, setSearchTerm] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('all');
  const [typeFilter, setTypeFilter] = useState<string>('all');

  // 渠道类型选项
  const channelTypes: { value: ChannelType; label: string; icon: React.ReactNode }[] = [
    { value: 'ALIPAY', label: '支付宝', icon: <CreditCard className="h-4 w-4" /> },
    { value: 'WECHAT', label: '微信支付', icon: <Smartphone className="h-4 w-4" /> },
    { value: 'BANK', label: '银行支付', icon: <CreditCard className="h-4 w-4" /> },
    { value: 'UNIONPAY', label: '银联支付', icon: <Globe className="h-4 w-4" /> },
  ];

  // 支付方式选项
  const paymentMethods = [
    { value: 'WEB', label: '网页支付' },
    { value: 'WAP', label: '手机网页支付' },
    { value: 'SCAN', label: '扫码支付' },
    { value: 'APP', label: 'APP支付' },
    { value: 'DEBIT_CARD', label: '借记卡' },
    { value: 'CREDIT_CARD', label: '信用卡' },
    { value: 'QUICK_PASS', label: '快捷支付' },
  ];

  // 获取渠道列表
  const fetchChannels = async () => {
    setLoading(true);
    try {
      const response = await paymentService.getChannels({
        search: searchTerm,
        status: statusFilter !== 'all' ? statusFilter : undefined,
        channelType: typeFilter !== 'all' ? typeFilter : undefined,
      });
      setChannels(response.data);
    } catch (error) {
      console.error('获取渠道列表失败:', error);
      toast({
        title: '获取渠道列表失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 创建渠道
  const handleCreateChannel = async () => {
    if (!channelForm.channelId.trim() || !channelForm.channelName.trim()) {
      toast({
        title: '请填写完整信息',
        variant: 'destructive',
      });
      return;
    }

    setLoading(true);
    try {
      await paymentService.createChannel(channelForm);

      toast({
        title: '渠道创建成功',
        description: `渠道 ${channelForm.channelName} 已创建`,
      });

      setCreateDialogOpen(false);
      resetForm();
      fetchChannels();
    } catch (error) {
      console.error('创建渠道失败:', error);
      toast({
        title: '创建渠道失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 更新渠道
  const handleUpdateChannel = async () => {
    if (!selectedChannel) return;

    setLoading(true);
    try {
      await paymentService.updateChannel(selectedChannel.channelId, channelForm);

      toast({
        title: '渠道更新成功',
        description: `渠道 ${channelForm.channelName} 已更新`,
      });

      setEditDialogOpen(false);
      setSelectedChannel(null);
      resetForm();
      fetchChannels();
    } catch (error) {
      console.error('更新渠道失败:', error);
      toast({
        title: '更新渠道失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    } finally {
      setLoading(false);
    }
  };

  // 删除渠道
  const handleDeleteChannel = async (channelId: string) => {
    if (!confirm('确定要删除这个渠道吗？此操作不可恢复。')) {
      return;
    }

    try {
      await paymentService.deleteChannel(channelId);

      toast({
        title: '渠道删除成功',
        description: '渠道已被删除',
      });

      fetchChannels();
    } catch (error) {
      console.error('删除渠道失败:', error);
      toast({
        title: '删除渠道失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    }
  };

  // 切换渠道状态
  const handleToggleStatus = async (channel: PaymentChannel) => {
    const newStatus = channel.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';

    try {
      await paymentService.updateChannelStatus(channel.channelId, newStatus);

      toast({
        title: '状态更新成功',
        description: `渠道 ${channel.channelName} 状态已更新为 ${newStatus === 'ACTIVE' ? '启用' : '禁用'}`,
      });

      fetchChannels();
    } catch (error) {
      console.error('更新状态失败:', error);
      toast({
        title: '更新状态失败',
        description: error instanceof Error ? error.message : '未知错误',
        variant: 'destructive',
      });
    }
  };

  // 打开编辑对话框
  const handleEditChannel = (channel: PaymentChannel) => {
    setSelectedChannel(channel);
    setChannelForm({
      channelId: channel.channelId,
      channelName: channel.channelName,
      channelType: channel.channelType,
      status: channel.status,
      priority: channel.priority,
      supportedMethods: channel.supportedMethods || [],
      feeConfig: channel.feeConfig || {
        rate: 0.006,
        fixedFee: 0.00,
        minFee: 0.00,
        maxFee: 0.00,
      },
      configData: channel.configData || {},
      routingRules: channel.routingRules || {},
      dailyQuota: channel.dailyQuota || 999999999.99,
      singleQuota: channel.singleQuota || 999999999.99,
    });
    setEditDialogOpen(true);
  };

  // 重置表单
  const resetForm = () => {
    setChannelForm({
      channelId: '',
      channelName: '',
      channelType: 'ALIPAY',
      status: 'ACTIVE',
      priority: 100,
      supportedMethods: [],
      feeConfig: {
        rate: 0.006,
        fixedFee: 0.00,
        minFee: 0.00,
        maxFee: 0.00,
      },
      configData: {},
      routingRules: {},
      dailyQuota: 999999999.99,
      singleQuota: 999999999.99,
    });
  };

  // 获取状态徽章
  const getStatusBadge = (status: ChannelStatus) => {
    const variants: Record<ChannelStatus, 'default' | 'secondary' | 'destructive' | 'outline'> = {
      ACTIVE: 'default',
      INACTIVE: 'secondary',
      MAINTENANCE: 'destructive',
    };

    const labels: Record<ChannelStatus, string> = {
      ACTIVE: '启用',
      INACTIVE: '禁用',
      MAINTENANCE: '维护中',
    };

    const icons: Record<ChannelStatus, React.ReactNode> = {
      ACTIVE: <CheckCircle className="h-3 w-3" />,
      INACTIVE: <XCircle className="h-3 w-3" />,
      MAINTENANCE: <AlertTriangle className="h-3 w-3" />,
    };

    return (
      <Badge variant={variants[status]} className="flex items-center space-x-1">
        {icons[status]}
        <span>{labels[status]}</span>
      </Badge>
    );
  };

  // 获取渠道类型徽章
  const getTypeBadge = (type: ChannelType) => {
    const typeInfo = channelTypes.find(t => t.value === type);
    return (
      <Badge variant="outline" className="flex items-center space-x-1">
        {typeInfo?.icon}
        <span>{typeInfo?.label}</span>
      </Badge>
    );
  };

  useEffect(() => {
    fetchChannels();
  }, [searchTerm, statusFilter, typeFilter]);

  return (
    <div className="space-y-6">
      {/* 头部操作栏 */}
      <Card>
        <CardHeader>
          <CardTitle className="flex items-center justify-between">
            <span>支付渠道管理</span>
            <div className="flex items-center space-x-2">
              <div className="relative">
                <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 h-4 w-4 text-gray-400" />
                <Input
                  placeholder="搜索渠道名称或ID..."
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  className="pl-10 w-[250px]"
                />
              </div>
              <Select value={statusFilter} onValueChange={setStatusFilter}>
                <SelectTrigger className="w-[120px]">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">全部状态</SelectItem>
                  <SelectItem value="ACTIVE">启用</SelectItem>
                  <SelectItem value="INACTIVE">禁用</SelectItem>
                  <SelectItem value="MAINTENANCE">维护中</SelectItem>
                </SelectContent>
              </Select>
              <Select value={typeFilter} onValueChange={setTypeFilter}>
                <SelectTrigger className="w-[120px]">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="all">全部类型</SelectItem>
                  {channelTypes.map((type) => (
                    <SelectItem key={type.value} value={type.value}>
                      {type.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              <Button onClick={fetchChannels}>
                <RefreshCw className="h-4 w-4 mr-2" />
                刷新
              </Button>
              <Dialog open={createDialogOpen} onOpenChange={setCreateDialogOpen}>
                <DialogTrigger asChild>
                  <Button>
                    <Plus className="h-4 w-4 mr-2" />
                    新增渠道
                  </Button>
                </DialogTrigger>
                <DialogContent className="max-w-4xl max-h-[80vh] overflow-y-auto">
                  <DialogHeader>
                    <DialogTitle>新增支付渠道</DialogTitle>
                    <DialogDescription>
                      配置新的支付渠道信息
                    </DialogDescription>
                  </DialogHeader>

                  <ChannelForm
                    form={channelForm}
                    onChange={setChannelForm}
                    onSubmit={handleCreateChannel}
                    loading={loading}
                    isEdit={false}
                  />
                </DialogContent>
              </Dialog>
            </div>
          </CardTitle>
        </CardHeader>
      </Card>

      {/* 渠道列表 */}
      <Card>
        <CardContent className="pt-6">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>渠道ID</TableHead>
                <TableHead>渠道名称</TableHead>
                <TableHead>类型</TableHead>
                <TableHead>状态</TableHead>
                <TableHead>优先级</TableHead>
                <TableHead>费率</TableHead>
                <TableHead>支持方式</TableHead>
                <TableHead>日限额</TableHead>
                <TableHead>单笔限额</TableHead>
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
              ) : channels.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={10} className="text-center py-8">
                    <div className="text-gray-500">暂无渠道数据</div>
                  </TableCell>
                </TableRow>
              ) : (
                channels.map((channel) => (
                  <TableRow key={channel.channelId}>
                    <TableCell className="font-mono text-sm">
                      {channel.channelId}
                    </TableCell>
                    <TableCell className="font-medium">
                      {channel.channelName}
                    </TableCell>
                    <TableCell>
                      {getTypeBadge(channel.channelType)}
                    </TableCell>
                    <TableCell>
                      {getStatusBadge(channel.status)}
                    </TableCell>
                    <TableCell>{channel.priority}</TableCell>
                    <TableCell>
                      {channel.feeConfig?.rate ? `${(channel.feeConfig.rate * 100).toFixed(2)}%` : '-'}
                    </TableCell>
                    <TableCell>
                      <div className="flex flex-wrap gap-1">
                        {channel.supportedMethods?.slice(0, 2).map((method) => (
                          <Badge key={method} variant="outline" className="text-xs">
                            {method}
                          </Badge>
                        ))}
                        {channel.supportedMethods && channel.supportedMethods.length > 2 && (
                          <Badge variant="outline" className="text-xs">
                            +{channel.supportedMethods.length - 2}
                          </Badge>
                        )}
                      </div>
                    </TableCell>
                    <TableCell>
                      {formatCurrency(channel.dailyQuota || 0, 'CNY')}
                    </TableCell>
                    <TableCell>
                      {formatCurrency(channel.singleQuota || 0, 'CNY')}
                    </TableCell>
                    <TableCell>
                      <div className="flex items-center space-x-2">
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => handleEditChannel(channel)}
                        >
                          <Edit className="h-4 w-4" />
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => handleToggleStatus(channel)}
                        >
                          {channel.status === 'ACTIVE' ? (
                            <XCircle className="h-4 w-4" />
                          ) : (
                            <CheckCircle className="h-4 w-4" />
                          )}
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => handleDeleteChannel(channel.channelId)}
                          className="text-red-600"
                        >
                          <Trash2 className="h-4 w-4" />
                        </Button>
                      </div>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      {/* 编辑渠道对话框 */}
      <Dialog open={editDialogOpen} onOpenChange={setEditDialogOpen}>
        <DialogContent className="max-w-4xl max-h-[80vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>编辑支付渠道</DialogTitle>
            <DialogDescription>
              修改支付渠道配置信息
            </DialogDescription>
          </DialogHeader>

          <ChannelForm
            form={channelForm}
            onChange={setChannelForm}
            onSubmit={handleUpdateChannel}
            loading={loading}
            isEdit={true}
          />

          <DialogFooter>
            <Button variant="outline" onClick={() => setEditDialogOpen(false)}>
              取消
            </Button>
            <Button onClick={handleUpdateChannel} disabled={loading}>
              {loading ? '保存中...' : '保存'}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
};

// 渠道表单组件
interface ChannelFormProps {
  form: any;
  onChange: (form: any) => void;
  onSubmit: () => void;
  loading: boolean;
  isEdit: boolean;
}

const ChannelForm: React.FC<ChannelFormProps> = ({
  form,
  onChange,
  onSubmit,
  loading,
  isEdit,
}) => {
  const channelTypes = [
    { value: 'ALIPAY', label: '支付宝' },
    { value: 'WECHAT', label: '微信支付' },
    { value: 'BANK', label: '银行支付' },
    { value: 'UNIONPAY', label: '银联支付' },
  ];

  const paymentMethods = [
    { value: 'WEB', label: '网页支付' },
    { value: 'WAP', label: '手机网页支付' },
    { value: 'SCAN', label: '扫码支付' },
    { value: 'APP', label: 'APP支付' },
    { value: 'DEBIT_CARD', label: '借记卡' },
    { value: 'CREDIT_CARD', label: '信用卡' },
    { value: 'QUICK_PASS', label: '快捷支付' },
  ];

  return (
    <div className="space-y-6">
      <Tabs defaultValue="basic" className="w-full">
        <TabsList className="grid w-full grid-cols-4">
          <TabsTrigger value="basic">基本信息</TabsTrigger>
          <TabsTrigger value="fees">费率配置</TabsTrigger>
          <TabsTrigger value="methods">支付方式</TabsTrigger>
          <TabsTrigger value="limits">限额设置</TabsTrigger>
        </TabsList>

        <TabsContent value="basic" className="space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="space-y-2">
              <Label htmlFor="channelId">渠道ID *</Label>
              <Input
                id="channelId"
                value={form.channelId}
                onChange={(e) => onChange({ ...form, channelId: e.target.value })}
                placeholder="唯一渠道标识"
                disabled={isEdit}
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="channelName">渠道名称 *</Label>
              <Input
                id="channelName"
                value={form.channelName}
                onChange={(e) => onChange({ ...form, channelName: e.target.value })}
                placeholder="渠道显示名称"
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="channelType">渠道类型 *</Label>
              <Select
                value={form.channelType}
                onValueChange={(value) => onChange({ ...form, channelType: value })}
              >
                <SelectTrigger>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {channelTypes.map((type) => (
                    <SelectItem key={type.value} value={type.value}>
                      {type.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>

            <div className="space-y-2">
              <Label htmlFor="status">渠道状态</Label>
              <Select
                value={form.status}
                onValueChange={(value) => onChange({ ...form, status: value })}
              >
                <SelectTrigger>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="ACTIVE">启用</SelectItem>
                  <SelectItem value="INACTIVE">禁用</SelectItem>
                  <SelectItem value="MAINTENANCE">维护中</SelectItem>
                </SelectContent>
              </Select>
            </div>

            <div className="space-y-2">
              <Label htmlFor="priority">优先级</Label>
              <Input
                id="priority"
                type="number"
                value={form.priority}
                onChange={(e) => onChange({ ...form, priority: parseInt(e.target.value) || 100 })}
                placeholder="数字越小优先级越高"
              />
              <p className="text-xs text-gray-500">
                数字越小优先级越高，范围 1-1000
              </p>
            </div>
          </div>
        </TabsContent>

        <TabsContent value="fees" className="space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="space-y-2">
              <Label htmlFor="rate">费率 (%)</Label>
              <Input
                id="rate"
                type="number"
                step="0.001"
                min="0"
                max="100"
                value={form.feeConfig?.rate || 0}
                onChange={(e) => onChange({
                  ...form,
                  feeConfig: { ...form.feeConfig, rate: parseFloat(e.target.value) || 0 }
                })}
              />
              <p className="text-xs text-gray-500">
                按交易金额的百分比收取，例如：0.6% 输入 0.006
              </p>
            </div>

            <div className="space-y-2">
              <Label htmlFor="fixedFee">固定手续费 (元)</Label>
              <Input
                id="fixedFee"
                type="number"
                step="0.01"
                min="0"
                value={form.feeConfig?.fixedFee || 0}
                onChange={(e) => onChange({
                  ...form,
                  feeConfig: { ...form.feeConfig, fixedFee: parseFloat(e.target.value) || 0 }
                })}
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="minFee">最低手续费 (元)</Label>
              <Input
                id="minFee"
                type="number"
                step="0.01"
                min="0"
                value={form.feeConfig?.minFee || 0}
                onChange={(e) => onChange({
                  ...form,
                  feeConfig: { ...form.feeConfig, minFee: parseFloat(e.target.value) || 0 }
                })}
              />
            </div>

            <div className="space-y-2">
              <Label htmlFor="maxFee">最高手续费 (元)</Label>
              <Input
                id="maxFee"
                type="number"
                step="0.01"
                min="0"
                value={form.feeConfig?.maxFee || 0}
                onChange={(e) => onChange({
                  ...form,
                  feeConfig: { ...form.feeConfig, maxFee: parseFloat(e.target.value) || 0 }
                })}
              />
            </div>
          </div>

          <Alert>
            <Settings className="h-4 w-4" />
            <AlertTitle>费率计算说明</AlertTitle>
            <AlertDescription>
              总手续费 = max(比例费用 + 固定费用, 最低手续费) 且不超过最高手续费
            </AlertDescription>
          </Alert>
        </TabsContent>

        <TabsContent value="methods" className="space-y-4">
          <div>
            <Label>支持的支付方式</Label>
            <p className="text-xs text-gray-500 mb-4">
              选择该渠道支持的支付方式
            </p>
            <div className="grid grid-cols-2 md:grid-cols-3 gap-4">
              {paymentMethods.map((method) => (
                <div key={method.value} className="flex items-center space-x-2">
                  <input
                    type="checkbox"
                    id={method.value}
                    checked={form.supportedMethods?.includes(method.value) || false}
                    onChange={(e) => {
                      const methods = form.supportedMethods || [];
                      if (e.target.checked) {
                        onChange({ ...form, supportedMethods: [...methods, method.value] });
                      } else {
                        onChange({ ...form, supportedMethods: methods.filter(m => m !== method.value) });
                      }
                    }}
                    className="rounded"
                  />
                  <Label htmlFor={method.value}>{method.label}</Label>
                </div>
              ))}
            </div>
          </div>
        </TabsContent>

        <TabsContent value="limits" className="space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="space-y-2">
              <Label htmlFor="dailyQuota">日交易限额 (元)</Label>
              <Input
                id="dailyQuota"
                type="number"
                step="0.01"
                min="0"
                value={form.dailyQuota || 0}
                onChange={(e) => onChange({ ...form, dailyQuota: parseFloat(e.target.value) || 0 })}
              />
              <p className="text-xs text-gray-500">
                单个自然日的最大交易金额限制
              </p>
            </div>

            <div className="space-y-2">
              <Label htmlFor="singleQuota">单笔交易限额 (元)</Label>
              <Input
                id="singleQuota"
                type="number"
                step="0.01"
                min="0"
                value={form.singleQuota || 0}
                onChange={(e) => onChange({ ...form, singleQuota: parseFloat(e.target.value) || 0 })}
              />
              <p className="text-xs text-gray-500">
                单笔交易的最大金额限制
              </p>
            </div>
          </div>
        </TabsContent>
      </Tabs>

      <div className="flex justify-end pt-6 border-t">
        <Button variant="outline" onClick={() => {}}>
          取消
        </Button>
        <Button onClick={onSubmit} disabled={loading}>
          {loading ? '保存中...' : (isEdit ? '更新' : '创建')}
        </Button>
      </div>
    </div>
  );
};