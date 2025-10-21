import React, { useState, useEffect } from 'react';
import {
  Merchant,
  ApiResponse,
  merchantService,
} from '@/services/merchantService';
import { formatDate, formatCurrency } from '@/utils/format';

interface MerchantListProps {
  onEdit?: (merchant: Merchant) => void;
  onView?: (merchant: Merchant) => void;
  onRefresh?: () => void;
}

const MerchantList: React.FC<MerchantListProps> = ({
  onEdit,
  onView,
  onRefresh,
}) => {
  const [merchants, setMerchants] = useState<Merchant[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [pageNum, setPageNum] = useState(1);
  const [pageSize] = useState(20);
  const [total, setTotal] = useState(0);

  const fetchMerchants = async () => {
    setLoading(true);
    setError(null);
    try {
      const response = await merchantService.listMerchants(
        statusFilter,
        pageNum,
        pageSize
      );
      if (response.code === 200 && response.data) {
        setMerchants(response.data);
      } else {
        setError(response.message || '获取商户列表失败');
      }
    } catch (err) {
      setError('网络错误，请稍后重试');
      console.error('获取商户列表失败:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchMerchants();
  }, [statusFilter, pageNum]);

  const handleStatusChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    setStatusFilter(e.target.value);
    setPageNum(1);
  };

  const handlePageChange = (newPage: number) => {
    setPageNum(newPage);
  };

  const handleActivate = async (merchantId: number) => {
    if (!confirm('确定要激活该商户吗？')) return;

    try {
      const response = await merchantService.activateMerchant(merchantId);
      if (response.code === 200) {
        alert('商户激活成功');
        fetchMerchants();
      } else {
        alert(response.message || '激活失败');
      }
    } catch (err) {
      alert('操作失败，请稍后重试');
      console.error('激活商户失败:', err);
    }
  };

  const handleSuspend = async (merchantId: number) => {
    const reason = prompt('请输入暂停原因：');
    if (!reason) return;

    try {
      const response = await merchantService.suspendMerchant(merchantId, reason);
      if (response.code === 200) {
        alert('商户暂停成功');
        fetchMerchants();
      } else {
        alert(response.message || '暂停失败');
      }
    } catch (err) {
      alert('操作失败，请稍后重试');
      console.error('暂停商户失败:', err);
    }
  };

  const getStatusBadge = (status: string) => {
    const statusMap = {
      PENDING: { text: '待审核', color: 'bg-yellow-100 text-yellow-800' },
      ACTIVE: { text: '已激活', color: 'bg-green-100 text-green-800' },
      SUSPENDED: { text: '已暂停', color: 'bg-red-100 text-red-800' },
      REJECTED: { text: '已拒绝', color: 'bg-gray-100 text-gray-800' },
    };

    const config = statusMap[status as keyof typeof statusMap] || statusMap.PENDING;
    return (
      <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${config.color}`}>
        {config.text}
      </span>
    );
  };

  const getRiskLevelBadge = (riskLevel: string) => {
    const riskMap = {
      LOW: { text: '低', color: 'bg-green-100 text-green-800' },
      MEDIUM: { text: '中', color: 'bg-yellow-100 text-yellow-800' },
      HIGH: { text: '高', color: 'bg-red-100 text-red-800' },
    };

    const config = riskMap[riskLevel as keyof typeof riskMap] || riskMap.LOW;
    return (
      <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${config.color}`}>
        {config.text}
      </span>
    );
  };

  if (loading && merchants.length === 0) {
    return (
      <div className="flex justify-center items-center h-64">
        <div className="text-gray-500">加载中...</div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="bg-red-50 border border-red-200 rounded-md p-4">
        <div className="text-red-700">{error}</div>
        <button
          onClick={fetchMerchants}
          className="mt-2 px-4 py-2 bg-red-600 text-white rounded hover:bg-red-700"
        >
          重试
        </button>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      {/* 筛选和操作栏 */}
      <div className="flex justify-between items-center">
        <div className="flex space-x-4">
          <select
            value={statusFilter}
            onChange={handleStatusChange}
            className="px-3 py-2 border border-gray-300 rounded-md focus:outline-none focus:ring-2 focus:ring-blue-500"
          >
            <option value="">全部状态</option>
            <option value="PENDING">待审核</option>
            <option value="ACTIVE">已激活</option>
            <option value="SUSPENDED">已暂停</option>
            <option value="REJECTED">已拒绝</option>
          </select>
        </div>
        <button
          onClick={() => {
            fetchMerchants();
            onRefresh?.();
          }}
          className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700"
        >
          刷新
        </button>
      </div>

      {/* 商户列表 */}
      <div className="bg-white shadow overflow-hidden sm:rounded-lg">
        <table className="min-w-full divide-y divide-gray-200">
          <thead className="bg-gray-50">
            <tr>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                商户编号
              </th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                商户名称
              </th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                联系人
              </th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                状态
              </th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                风险等级
              </th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                手续费率
              </th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                创建时间
              </th>
              <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">
                操作
              </th>
            </tr>
          </thead>
          <tbody className="bg-white divide-y divide-gray-200">
            {merchants.map((merchant) => (
              <tr key={merchant.merchantId} className="hover:bg-gray-50">
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  {merchant.merchantNo}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  {merchant.merchantName}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  {merchant.contactPerson}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  {getStatusBadge(merchant.status)}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  {getRiskLevelBadge(merchant.riskLevel)}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  {(merchant.feeRate * 100).toFixed(2)}%
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-900">
                  {formatDate(merchant.createdAt)}
                </td>
                <td className="px-6 py-4 whitespace-nowrap text-sm font-medium">
                  <div className="flex space-x-2">
                    <button
                      onClick={() => onView?.(merchant)}
                      className="text-blue-600 hover:text-blue-900"
                    >
                      查看
                    </button>
                    <button
                      onClick={() => onEdit?.(merchant)}
                      className="text-indigo-600 hover:text-indigo-900"
                    >
                      编辑
                    </button>
                    {merchant.status === 'PENDING' && (
                      <button
                        onClick={() => handleActivate(merchant.merchantId)}
                        className="text-green-600 hover:text-green-900"
                      >
                        激活
                      </button>
                    )}
                    {merchant.status === 'ACTIVE' && (
                      <button
                        onClick={() => handleSuspend(merchant.merchantId)}
                        className="text-red-600 hover:text-red-900"
                      >
                        暂停
                      </button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {/* 分页 */}
      <div className="flex justify-between items-center">
        <div className="text-sm text-gray-700">
          显示 {merchants.length} 条记录
        </div>
        <div className="flex space-x-2">
          <button
            onClick={() => handlePageChange(pageNum - 1)}
            disabled={pageNum <= 1}
            className="px-3 py-1 bg-gray-200 text-gray-700 rounded hover:bg-gray-300 disabled:opacity-50"
          >
            上一页
          </button>
          <span className="px-3 py-1">
            第 {pageNum} 页
          </span>
          <button
            onClick={() => handlePageChange(pageNum + 1)}
            disabled={merchants.length < pageSize}
            className="px-3 py-1 bg-gray-200 text-gray-700 rounded hover:bg-gray-300 disabled:opacity-50"
          >
            下一页
          </button>
        </div>
      </div>
    </div>
  );
};

export default MerchantList;