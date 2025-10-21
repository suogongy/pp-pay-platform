import { OrderFormData, OrderFormErrors, CreateOrderItemRequest } from '@/types/order';

// 订单验证规则
export const ORDER_VALIDATION_RULES = {
  subject: {
    required: true,
    minLength: 2,
    maxLength: 256
  },
  description: {
    required: false,
    maxLength: 1000
  },
  orderAmount: {
    required: true,
    min: 0.01,
    max: 999999.99
  },
  currency: {
    required: true,
    allowed: ['CNY', 'USD', 'EUR', 'JPY', 'GBP', 'HKD', 'TWD']
  },
  merchantOrderId: {
    required: true,
    minLength: 1,
    maxLength: 128,
    pattern: /^[a-zA-Z0-9_-]+$/
  },
  orderItem: {
    productName: {
      required: true,
      minLength: 1,
      maxLength: 256
    },
    unitPrice: {
      required: true,
      min: 0.01,
      max: 999999.99
    },
    quantity: {
      required: true,
      min: 1,
      max: 9999
    }
  }
};

// 验证订单表单
export const validateOrderForm = (formData: OrderFormData): OrderFormErrors => {
  const errors: OrderFormErrors = {};

  // 验证订单标题
  if (!formData.subject || formData.subject.trim().length === 0) {
    errors.subject = '订单标题不能为空';
  } else if (formData.subject.trim().length < ORDER_VALIDATION_RULES.subject.minLength) {
    errors.subject = `订单标题至少需要${ORDER_VALIDATION_RULES.subject.minLength}个字符`;
  } else if (formData.subject.trim().length > ORDER_VALIDATION_RULES.subject.maxLength) {
    errors.subject = `订单标题不能超过${ORDER_VALIDATION_RULES.subject.maxLength}个字符`;
  }

  // 验证订单描述
  if (formData.description && formData.description.length > ORDER_VALIDATION_RULES.description.maxLength) {
    errors.description = `订单描述不能超过${ORDER_VALIDATION_RULES.description.maxLength}个字符`;
  }

  // 验证订单金额
  if (!formData.orderAmount || formData.orderAmount <= 0) {
    errors.orderAmount = '订单金额必须大于0';
  } else if (formData.orderAmount < ORDER_VALIDATION_RULES.orderAmount.min) {
    errors.orderAmount = `订单金额不能小于${ORDER_VALIDATION_RULES.orderAmount.min}`;
  } else if (formData.orderAmount > ORDER_VALIDATION_RULES.orderAmount.max) {
    errors.orderAmount = `订单金额不能大于${ORDER_VALIDATION_RULES.orderAmount.max}`;
  }

  // 验证货币类型
  if (!formData.currency) {
    errors.currency = '货币类型不能为空';
  } else if (!ORDER_VALIDATION_RULES.currency.allowed.includes(formData.currency)) {
    errors.currency = '不支持的货币类型';
  }

  // 验证商户订单号
  if (!formData.merchantOrderId || formData.merchantOrderId.trim().length === 0) {
    errors.merchantOrderId = '商户订单号不能为空';
  } else if (formData.merchantOrderId.trim().length < ORDER_VALIDATION_RULES.merchantOrderId.minLength) {
    errors.merchantOrderId = '商户订单号不能为空';
  } else if (formData.merchantOrderId.trim().length > ORDER_VALIDATION_RULES.merchantOrderId.maxLength) {
    errors.merchantOrderId = `商户订单号不能超过${ORDER_VALIDATION_RULES.merchantOrderId.maxLength}个字符`;
  } else if (!ORDER_VALIDATION_RULES.merchantOrderId.pattern.test(formData.merchantOrderId.trim())) {
    errors.merchantOrderId = '商户订单号只能包含字母、数字、下划线和连字符';
  }

  // 验证订单项
  if (formData.orderItems && formData.orderItems.length > 0) {
    formData.orderItems.forEach((item, index) => {
      const itemErrors: any = {};

      // 验证商品名称
      if (!item.productName || item.productName.trim().length === 0) {
        itemErrors.productName = '商品名称不能为空';
      } else if (item.productName.trim().length < ORDER_VALIDATION_RULES.orderItem.productName.minLength) {
        itemErrors.productName = '商品名称不能为空';
      } else if (item.productName.trim().length > ORDER_VALIDATION_RULES.orderItem.productName.maxLength) {
        itemErrors.productName = `商品名称不能超过${ORDER_VALIDATION_RULES.orderItem.productName.maxLength}个字符`;
      }

      // 验证单价
      if (!item.unitPrice || item.unitPrice <= 0) {
        itemErrors.unitPrice = '商品单价必须大于0';
      } else if (item.unitPrice < ORDER_VALIDATION_RULES.orderItem.unitPrice.min) {
        itemErrors.unitPrice = `商品单价不能小于${ORDER_VALIDATION_RULES.orderItem.unitPrice.min}`;
      } else if (item.unitPrice > ORDER_VALIDATION_RULES.orderItem.unitPrice.max) {
        itemErrors.unitPrice = `商品单价不能大于${ORDER_VALIDATION_RULES.orderItem.unitPrice.max}`;
      }

      // 验证数量
      if (!item.quantity || item.quantity <= 0) {
        itemErrors.quantity = '商品数量必须大于0';
      } else if (item.quantity < ORDER_VALIDATION_RULES.orderItem.quantity.min) {
        itemErrors.quantity = `商品数量不能小于${ORDER_VALIDATION_RULES.orderItem.quantity.min}`;
      } else if (item.quantity > ORDER_VALIDATION_RULES.orderItem.quantity.max) {
        itemErrors.quantity = `商品数量不能大于${ORDER_VALIDATION_RULES.orderItem.quantity.max}`;
      }

      // 验证总价
      const calculatedTotal = item.unitPrice * item.quantity;
      if (Math.abs(calculatedTotal - item.totalPrice) > 0.01) {
        itemErrors.totalPrice = '总价计算错误，请检查单价和数量';
      }

      if (Object.keys(itemErrors).length > 0) {
        errors.orderItems = errors.orderItems || {};
        errors.orderItems[index] = itemErrors;
      }
    });
  }

  return errors;
};

// 验证订单项
export const validateOrderItem = (item: CreateOrderItemRequest): any => {
  const errors: any = {};

  // 验证商品名称
  if (!item.productName || item.productName.trim().length === 0) {
    errors.productName = '商品名称不能为空';
  } else if (item.productName.trim().length < ORDER_VALIDATION_RULES.orderItem.productName.minLength) {
    errors.productName = '商品名称不能为空';
  } else if (item.productName.trim().length > ORDER_VALIDATION_RULES.orderItem.productName.maxLength) {
    errors.productName = `商品名称不能超过${ORDER_VALIDATION_RULES.orderItem.productName.maxLength}个字符`;
  }

  // 验证单价
  if (!item.unitPrice || item.unitPrice <= 0) {
    errors.unitPrice = '商品单价必须大于0';
  } else if (item.unitPrice < ORDER_VALIDATION_RULES.orderItem.unitPrice.min) {
    errors.unitPrice = `商品单价不能小于${ORDER_VALIDATION_RULES.orderItem.unitPrice.min}`;
  } else if (item.unitPrice > ORDER_VALIDATION_RULES.orderItem.unitPrice.max) {
    errors.unitPrice = `商品单价不能大于${ORDER_VALIDATION_RULES.orderItem.unitPrice.max}`;
  }

  // 验证数量
  if (!item.quantity || item.quantity <= 0) {
    errors.quantity = '商品数量必须大于0';
  } else if (item.quantity < ORDER_VALIDATION_RULES.orderItem.quantity.min) {
    errors.quantity = `商品数量不能小于${ORDER_VALIDATION_RULES.orderItem.quantity.min}`;
  } else if (item.quantity > ORDER_VALIDATION_RULES.orderItem.quantity.max) {
    errors.quantity = `商品数量不能大于${ORDER_VALIDATION_RULES.orderItem.quantity.max}`;
  }

  // 验证总价
  const calculatedTotal = item.unitPrice * item.quantity;
  if (Math.abs(calculatedTotal - item.totalPrice) > 0.01) {
    errors.totalPrice = '总价计算错误，请检查单价和数量';
  }

  return errors;
};

// 检查表单是否有错误
export const hasFormErrors = (errors: OrderFormErrors): boolean => {
  if (Object.keys(errors).length === 0) {
    return false;
  }

  // 检查是否有订单项错误
  if (errors.orderItems) {
    return Object.keys(errors.orderItems).some(index => {
      const itemErrors = errors.orderItems![parseInt(index)];
      return itemErrors && Object.keys(itemErrors).length > 0;
    });
  }

  return true;
};

// 获取第一个错误消息
export const getFirstErrorMessage = (errors: OrderFormErrors): string | null => {
  // 检查基本字段错误
  const basicFields = ['subject', 'description', 'orderAmount', 'currency', 'merchantOrderId'];
  for (const field of basicFields) {
    if (errors[field as keyof OrderFormErrors]) {
      return errors[field as keyof OrderFormErrors] as string;
    }
  }

  // 检查订单项错误
  if (errors.orderItems) {
    for (const index in errors.orderItems) {
      const itemErrors = errors.orderItems![parseInt(index)];
      if (itemErrors) {
        const itemFields = ['productName', 'unitPrice', 'quantity', 'totalPrice'];
        for (const field of itemFields) {
          if (itemErrors[field]) {
            return `第${parseInt(index) + 1}个商品：${itemErrors[field]}`;
          }
        }
      }
    }
  }

  return null;
};

// 计算订单总价
export const calculateOrderTotal = (orderItems: CreateOrderItemRequest[]): number => {
  return orderItems.reduce((total, item) => total + item.totalPrice, 0);
};

// 实时验证（用于输入框变化时）
export const validateField = (field: string, value: any): string | null => {
  switch (field) {
    case 'subject':
      if (!value || value.trim().length === 0) {
        return '订单标题不能为空';
      } else if (value.trim().length < ORDER_VALIDATION_RULES.subject.minLength) {
        return `订单标题至少需要${ORDER_VALIDATION_RULES.subject.minLength}个字符`;
      } else if (value.trim().length > ORDER_VALIDATION_RULES.subject.maxLength) {
        return `订单标题不能超过${ORDER_VALIDATION_RULES.subject.maxLength}个字符`;
      }
      break;

    case 'description':
      if (value && value.length > ORDER_VALIDATION_RULES.description.maxLength) {
        return `订单描述不能超过${ORDER_VALIDATION_RULES.description.maxLength}个字符`;
      }
      break;

    case 'orderAmount':
      if (!value || value <= 0) {
        return '订单金额必须大于0';
      } else if (value < ORDER_VALIDATION_RULES.orderAmount.min) {
        return `订单金额不能小于${ORDER_VALIDATION_RULES.orderAmount.min}`;
      } else if (value > ORDER_VALIDATION_RULES.orderAmount.max) {
        return `订单金额不能大于${ORDER_VALIDATION_RULES.orderAmount.max}`;
      }
      break;

    case 'currency':
      if (!value) {
        return '货币类型不能为空';
      } else if (!ORDER_VALIDATION_RULES.currency.allowed.includes(value)) {
        return '不支持的货币类型';
      }
      break;

    case 'merchantOrderId':
      if (!value || value.trim().length === 0) {
        return '商户订单号不能为空';
      } else if (value.trim().length > ORDER_VALIDATION_RULES.merchantOrderId.maxLength) {
        return `商户订单号不能超过${ORDER_VALIDATION_RULES.merchantOrderId.maxLength}个字符`;
      } else if (!ORDER_VALIDATION_RULES.merchantOrderId.pattern.test(value.trim())) {
        return '商户订单号只能包含字母、数字、下划线和连字符';
      }
      break;

    default:
      return null;
  }

  return null;
};

// 清理表单数据
export const sanitizeFormData = (formData: OrderFormData): OrderFormData => {
  return {
    ...formData,
    subject: formData.subject?.trim() || '',
    description: formData.description?.trim() || '',
    merchantOrderId: formData.merchantOrderId?.trim() || '',
    orderItems: formData.orderItems?.map(item => ({
      ...item,
      productName: item.productName?.trim() || '',
      productDescription: item.productDescription?.trim() || ''
    })) || []
  };
};

export default {
  ORDER_VALIDATION_RULES,
  validateOrderForm,
  validateOrderItem,
  hasFormErrors,
  getFirstErrorMessage,
  calculateOrderTotal,
  validateField,
  sanitizeFormData
};