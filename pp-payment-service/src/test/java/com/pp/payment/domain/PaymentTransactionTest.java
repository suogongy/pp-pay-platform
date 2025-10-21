/**
 * 支付交易聚合根测试
 *
 * 测试支付交易的完整生命周期和状态转换
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.payment.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 支付交易聚合根测试
 */
@DisplayName("支付交易聚合根测试")
class PaymentTransactionTest {

    private static final String ORDER_ID = "ORDER_001";
    private static final Long MERCHANT_ID = 1001L;
    private static final BigDecimal AMOUNT = new BigDecimal("100.00");
    private static final String PAYMENT_METHOD = "ALIPAY";
    private static final String CHANNEL_ID = "ALIPAY_001";
    private static final String CUSTOMER_ID = "CUSTOMER_001";

    private PaymentTransaction transaction;

    @BeforeEach
    void setUp() {
        transaction = PaymentTransaction.create(
                ORDER_ID, MERCHANT_ID, AMOUNT, PAYMENT_METHOD, CHANNEL_ID, CUSTOMER_ID
        );
    }

    @Nested
    @DisplayName("创建支付交易测试")
    class CreatePaymentTransactionTest {

        @Test
        @DisplayName("应该成功创建支付交易")
        void shouldCreatePaymentTransactionSuccessfully() {
            assertNotNull(transaction);
            assertNotNull(transaction.getTransactionId());
            assertEquals(ORDER_ID, transaction.getOrderId());
            assertEquals(MERCHANT_ID, transaction.getMerchantId());
            assertEquals(AMOUNT, transaction.getAmount());
            assertEquals(PAYMENT_METHOD, transaction.getPaymentMethod());
            assertEquals(CHANNEL_ID, transaction.getChannelId());
            assertEquals(CUSTOMER_ID, transaction.getCustomerId());
            assertEquals(PaymentTransaction.PaymentStatus.PENDING, transaction.getStatus());
            assertNotNull(transaction.getCreatedAt());
            assertNotNull(transaction.getDomainEvents());
            assertFalse(transaction.getDomainEvents().isEmpty());
        }

        @Test
        @DisplayName("创建支付交易应该触发创建事件")
        void shouldFireCreateEvent() {
            assertEquals(1, transaction.getDomainEvents().size());
            assertTrue(transaction.getDomainEvents().get(0) instanceof PaymentTransaction.PaymentCreatedEvent);
        }
    }

    @Nested
    @DisplayName("支付处理测试")
    class PaymentProcessingTest {

        @Test
        @DisplayName("应该成功开始处理支付")
        void shouldBeginProcessingSuccessfully() {
            transaction.beginProcessing();

            assertEquals(PaymentTransaction.PaymentStatus.PROCESSING, transaction.getStatus());
            assertNotNull(transaction.getStartedAt());
        }

        @Test
        @DisplayName("开始处理应该触发处理事件")
        void shouldFireProcessingEvent() {
            int initialEventCount = transaction.getDomainEvents().size();
            transaction.beginProcessing();

            assertEquals(initialEventCount + 1, transaction.getDomainEvents().size());
            assertTrue(transaction.getDomainEvents().stream()
                    .anyMatch(event -> event instanceof PaymentTransaction.PaymentProcessingStartedEvent));
        }

        @Test
        @DisplayName("非待处理状态不应该开始处理")
        void shouldNotBeginProcessingFromNonPendingState() {
            transaction.fail("Test failure");

            assertThrows(IllegalStateException.class, () -> transaction.beginProcessing());
        }
    }

    @Nested
    @DisplayName("支付完成测试")
    class PaymentCompletionTest {

        @BeforeEach
        void setUp() {
            transaction.beginProcessing();
        }

        @Test
        @DisplayName("应该成功完成支付")
        void shouldCompletePaymentSuccessfully() {
            String channelTransactionId = "CHANNEL_TXN_001";
            BigDecimal actualAmount = new BigDecimal("100.00");
            BigDecimal feeAmount = new BigDecimal("0.60");

            transaction.complete(channelTransactionId, actualAmount, feeAmount);

            assertEquals(PaymentTransaction.PaymentStatus.SUCCESS, transaction.getStatus());
            assertEquals(channelTransactionId, transaction.getChannelTransactionId());
            assertEquals(actualAmount, transaction.getActualAmount());
            assertEquals(feeAmount, transaction.getFeeAmount());
            assertNotNull(transaction.getCompletedAt());
        }

        @Test
        @DisplayName("完成支付应该触发完成事件")
        void shouldFireCompleteEvent() {
            int initialEventCount = transaction.getDomainEvents().size();
            transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60"));

            assertEquals(initialEventCount + 1, transaction.getDomainEvents().size());
            assertTrue(transaction.getDomainEvents().stream()
                    .anyMatch(event -> event instanceof PaymentTransaction.PaymentCompletedEvent));
        }

        @Test
        @DisplayName("非处理中状态不应该完成支付")
        void shouldNotCompleteFromNonProcessingState() {
            transaction.cancel("Test cancel");

            assertThrows(IllegalStateException.class,
                    () -> transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60")));
        }
    }

    @Nested
    @DisplayName("支付失败测试")
    class PaymentFailureTest {

        @BeforeEach
        void setUp() {
            transaction.beginProcessing();
        }

        @Test
        @DisplayName("应该成功处理支付失败")
        void shouldFailPaymentSuccessfully() {
            String failureReason = "支付渠道返回失败";

            transaction.fail(failureReason);

            assertEquals(PaymentTransaction.PaymentStatus.FAILED, transaction.getStatus());
            assertEquals(failureReason, transaction.getFailureReason());
            assertNotNull(transaction.getFailedAt());
        }

        @Test
        @DisplayName("支付失败应该触发失败事件")
        void shouldFireFailEvent() {
            int initialEventCount = transaction.getDomainEvents().size();
            transaction.fail("Test failure");

            assertEquals(initialEventCount + 1, transaction.getDomainEvents().size());
            assertTrue(transaction.getDomainEvents().stream()
                    .anyMatch(event -> event instanceof PaymentTransaction.PaymentFailedEvent));
        }

        @Test
        @DisplayName("非处理中状态不应该设置失败")
        void shouldNotFailFromNonProcessingState() {
            transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60"));

            assertThrows(IllegalStateException.class, () -> transaction.fail("Test failure"));
        }
    }

    @Nested
    @DisplayName("支付取消测试")
    class PaymentCancellationTest {

        @Test
        @DisplayName("应该成功取消待处理支付")
        void shouldCancelPendingPaymentSuccessfully() {
            String cancelReason = "用户主动取消";

            transaction.cancel(cancelReason);

            assertEquals(PaymentTransaction.PaymentStatus.CANCELLED, transaction.getStatus());
            assertEquals(cancelReason, transaction.getCancelReason());
            assertNotNull(transaction.getCancelledAt());
        }

        @Test
        @DisplayName("应该成功取消处理中支付")
        void shouldCancelProcessingPaymentSuccessfully() {
            transaction.beginProcessing();
            String cancelReason = "超时取消";

            transaction.cancel(cancelReason);

            assertEquals(PaymentTransaction.PaymentStatus.CANCELLED, transaction.getStatus());
            assertEquals(cancelReason, transaction.getCancelReason());
        }

        @Test
        @DisplayName("取消支付应该触发取消事件")
        void shouldFireCancelEvent() {
            int initialEventCount = transaction.getDomainEvents().size();
            transaction.cancel("Test cancel");

            assertEquals(initialEventCount + 1, transaction.getDomainEvents().size());
            assertTrue(transaction.getDomainEvents().stream()
                    .anyMatch(event -> event instanceof PaymentTransaction.PaymentCancelledEvent));
        }

        @Test
        @DisplayName("已完成支付不应该取消")
        void shouldNotCancelCompletedPayment() {
            transaction.beginProcessing();
            transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60"));

            assertThrows(IllegalStateException.class, () -> transaction.cancel("Test cancel"));
        }
    }

    @Nested
    @DisplayName("业务规则测试")
    class BusinessRulesTest {

        @Test
        @DisplayName("应该检查是否过期")
        void shouldCheckExpiration() {
            assertFalse(transaction.isExpired());

            // 设置过期时间到过去
            transaction.setExpiredAt(LocalDateTime.now().minusMinutes(1));
            assertTrue(transaction.isExpired());
        }

        @Test
        @DisplayName("应该检查是否可以取消")
        void shouldCheckCancellable() {
            assertTrue(transaction.isCancellable());

            transaction.beginProcessing();
            assertTrue(transaction.isCancellable());

            transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60"));
            assertFalse(transaction.isCancellable());
        }

        @Test
        @DisplayName("应该检查是否可以退款")
        void shouldCheckRefundable() {
            assertFalse(transaction.isRefundable());

            transaction.beginProcessing();
            transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60"));
            assertTrue(transaction.isRefundable());
        }

        @Test
        @DisplayName("应该获取状态描述")
        void shouldGetStatusDescription() {
            assertEquals("待处理", transaction.getStatusDescription());

            transaction.beginProcessing();
            assertEquals("处理中", transaction.getStatusDescription());

            transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60"));
            assertEquals("成功", transaction.getStatusDescription());
        }
    }

    @Nested
    @DisplayName("领域事件测试")
    class DomainEventsTest {

        @Test
        @DisplayName("应该清除领域事件")
        void shouldClearDomainEvents() {
            assertFalse(transaction.getDomainEvents().isEmpty());

            transaction.clearDomainEvents();

            assertTrue(transaction.getDomainEvents().isEmpty());
        }

        @Test
        @DisplayName("状态变更应该产生相应事件")
        void shouldGenerateEventsForStateChanges() {
            int initialEventCount = transaction.getDomainEvents().size();

            transaction.beginProcessing();
            transaction.complete("CHANNEL_TXN_001", AMOUNT, new BigDecimal("0.60"));

            assertEquals(initialEventCount + 2, transaction.getDomainEvents().size());
            assertTrue(transaction.getDomainEvents().stream()
                    .anyMatch(event -> event instanceof PaymentTransaction.PaymentProcessingStartedEvent));
            assertTrue(transaction.getDomainEvents().stream()
                    .anyMatch(event -> event instanceof PaymentTransaction.PaymentCompletedEvent));
        }
    }
}