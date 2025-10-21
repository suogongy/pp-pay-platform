import React, { useState } from 'react';
import MerchantList from '@/components/merchant/MerchantList';
import MerchantForm from '@/components/merchant/MerchantForm';
import MerchantDetail from '@/components/merchant/MerchantDetail';
import { Merchant } from '@/types/merchant';

type ViewType = 'list' | 'create' | 'edit' | 'detail';

const MerchantPage: React.FC = () => {
  const [currentView, setCurrentView] = useState<ViewType>('list');
  const [selectedMerchant, setSelectedMerchant] = useState<Merchant | null>(null);

  const handleEdit = (merchant: Merchant) => {
    setSelectedMerchant(merchant);
    setCurrentView('edit');
  };

  const handleView = (merchant: Merchant) => {
    setSelectedMerchant(merchant);
    setCurrentView('detail');
  };

  const handleCreate = () => {
    setSelectedMerchant(null);
    setCurrentView('create');
  };

  const handleFormClose = () => {
    setCurrentView('list');
    setSelectedMerchant(null);
  };

  const handleFormSave = () => {
    setCurrentView('list');
    setSelectedMerchant(null);
  };

  return (
    <div className="container mx-auto px-4 py-8">
      <div className="mb-8">
        <h1 className="text-3xl font-bold text-gray-900">商户管理</h1>
        <p className="mt-2 text-gray-600">
          管理商户信息、审核商户申请、配置API密钥
        </p>
      </div>

      {currentView === 'list' && (
        <div>
          <div className="mb-6 flex justify-between items-center">
            <div>
              <h2 className="text-xl font-semibold text-gray-900">商户列表</h2>
              <p className="text-gray-600">查看和管理所有商户</p>
            </div>
            <button
              onClick={handleCreate}
              className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700"
            >
              新增商户
            </button>
          </div>
          <MerchantList
            onEdit={handleEdit}
            onView={handleView}
            onRefresh={() => console.log('刷新商户列表')}
          />
        </div>
      )}

      {currentView === 'create' && (
        <div>
          <div className="mb-6">
            <h2 className="text-xl font-semibold text-gray-900">新增商户</h2>
            <p className="text-gray-600">创建新的商户账户</p>
          </div>
          <MerchantForm
            merchant={null}
            onSave={handleFormSave}
            onCancel={handleFormClose}
          />
        </div>
      )}

      {currentView === 'edit' && (
        <div>
          <div className="mb-6">
            <h2 className="text-xl font-semibold text-gray-900">编辑商户</h2>
            <p className="text-gray-600">修改商户信息</p>
          </div>
          <MerchantForm
            merchant={selectedMerchant}
            onSave={handleFormSave}
            onCancel={handleFormClose}
          />
        </div>
      )}

      {currentView === 'detail' && selectedMerchant && (
        <div>
          <div className="mb-6">
            <h2 className="text-xl font-semibold text-gray-900">商户详情</h2>
            <p className="text-gray-600">查看商户完整信息</p>
          </div>
          <MerchantDetail
            merchant={selectedMerchant}
            onEdit={() => handleEdit(selectedMerchant)}
            onClose={() => setCurrentView('list')}
          />
        </div>
      )}
    </div>
  );
};

export default MerchantPage;