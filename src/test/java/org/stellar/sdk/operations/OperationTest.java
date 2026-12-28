package org.stellar.sdk.operations;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.Test;
import org.stellar.sdk.Asset;
import org.stellar.sdk.AssetTypeNative;
import org.stellar.sdk.Price;

public class OperationTest {
  private static final String ACCOUNT_ID =
      "GDW6AUTBXTOC7FIKUO5BOO3OGLK4SF7ZPOBLMQHMZDI45J2Z6VXRB5NR";
  private static final Asset XLM = new AssetTypeNative();
  private static final Asset USD = Asset.create("USD:" + ACCOUNT_ID);

  @Test
  public void testToXdrAmount() {
    assertEquals(0L, Operation.toXdrAmount(new BigDecimal("0.0000000")));
    assertEquals(1L, Operation.toXdrAmount(new BigDecimal("0.0000001")));
    assertEquals(10000000L, Operation.toXdrAmount(new BigDecimal("1")));
    assertEquals(1000000000L, Operation.toXdrAmount(new BigDecimal("100.0000000")));
    assertEquals(-1000000000L, Operation.toXdrAmount(new BigDecimal("-100.0000000")));
    assertEquals(1000000001L, Operation.toXdrAmount(new BigDecimal("100.0000001")));
    assertEquals(1230000001L, Operation.toXdrAmount(new BigDecimal("123.0000001")));
    assertEquals(
        9223372036854775807L, Operation.toXdrAmount(new BigDecimal("922337203685.4775807")));
    assertEquals(
        -9223372036854775808L, Operation.toXdrAmount(new BigDecimal("-922337203685.4775808")));
    assertEquals(922337203686L, Operation.toXdrAmount(new BigDecimal("92233.7203686")));
    assertEquals(-922337203686L, Operation.toXdrAmount(new BigDecimal("-92233.7203686")));
    assertEquals(11234567L, Operation.toXdrAmount(new BigDecimal("1.1234567")));
    assertEquals(729912843007381L, Operation.toXdrAmount(new BigDecimal("72991284.3007381")));
    assertEquals(729912843007381L, Operation.toXdrAmount(new BigDecimal("72991284.30073810")));
    assertEquals(
        1014016711446800155L, Operation.toXdrAmount(new BigDecimal("101401671144.6800155")));
  }

  @Test
  public void testToXdrAmountThrow() {
    assertThrows(
        ArithmeticException.class, () -> Operation.toXdrAmount(new BigDecimal("0.00000001")));
    assertThrows(
        ArithmeticException.class, () -> Operation.toXdrAmount(new BigDecimal("123.00000001")));
    assertThrows(
        ArithmeticException.class,
        () -> Operation.toXdrAmount(new BigDecimal("922337203685.4775808")));
    assertThrows(
        ArithmeticException.class, () -> Operation.toXdrAmount(new BigDecimal("922337203686")));
    assertThrows(
        ArithmeticException.class,
        () -> Operation.toXdrAmount(new BigDecimal("-922337203685.4775809")));
    assertThrows(
        ArithmeticException.class, () -> Operation.toXdrAmount(new BigDecimal("-922337203686")));
    assertThrows(
        ArithmeticException.class,
        () -> Operation.toXdrAmount(new BigDecimal("1000000000000.0000000")));
    assertThrows(
        ArithmeticException.class, () -> Operation.toXdrAmount(new BigDecimal("1000000000000")));
    assertThrows(
        ArithmeticException.class, () -> Operation.toXdrAmount(new BigDecimal("0.12345678")));
  }

  @Test
  public void testFromXdrAmount() {
    assertEquals(0, new BigDecimal("0").compareTo(Operation.fromXdrAmount(0L)));
    assertEquals(0, new BigDecimal("0.0000001").compareTo(Operation.fromXdrAmount(1L)));
    assertEquals(0, new BigDecimal("1").compareTo(Operation.fromXdrAmount(10000000L)));
    assertEquals(0, new BigDecimal("100.0000000").compareTo(Operation.fromXdrAmount(1000000000L)));
    assertEquals(
        0, new BigDecimal("-100.0000000").compareTo(Operation.fromXdrAmount(-1000000000L)));
    assertEquals(0, new BigDecimal("100.0000001").compareTo(Operation.fromXdrAmount(1000000001L)));
    assertEquals(0, new BigDecimal("123.0000001").compareTo(Operation.fromXdrAmount(1230000001L)));
    assertEquals(
        0,
        new BigDecimal("922337203685.4775807")
            .compareTo(Operation.fromXdrAmount(9223372036854775807L)));
    assertEquals(
        0,
        new BigDecimal("-922337203685.4775808")
            .compareTo(Operation.fromXdrAmount(-9223372036854775808L)));
    assertEquals(
        0, new BigDecimal("92233.7203686").compareTo(Operation.fromXdrAmount(922337203686L)));
    assertEquals(
        0, new BigDecimal("-92233.7203686").compareTo(Operation.fromXdrAmount(-922337203686L)));
    assertEquals(0, new BigDecimal("1.1234567").compareTo(Operation.fromXdrAmount(11234567L)));
    assertEquals(
        0, new BigDecimal("72991284.3007381").compareTo(Operation.fromXdrAmount(729912843007381L)));
    assertEquals(
        0,
        new BigDecimal("72991284.30073810").compareTo(Operation.fromXdrAmount(729912843007381L)));
    assertEquals(
        0,
        new BigDecimal("101401671144.6800155")
            .compareTo(Operation.fromXdrAmount(1014016711446800155L)));
  }

  @Test
  public void testFormatAmountScale_ScaleLessThan7() {
    BigDecimal value = new BigDecimal("1.23");
    BigDecimal expected = new BigDecimal("1.2300000");
    BigDecimal actual = Operation.formatAmountScale(value);
    assertEquals(expected, actual);
  }

  @Test
  public void testFormatAmountScale_ScaleEqualTo7() {
    BigDecimal value = new BigDecimal("2.3456789");
    BigDecimal expected = new BigDecimal("2.3456789");
    BigDecimal actual = Operation.formatAmountScale(value);
    assertEquals(expected, actual);
  }

  @Test(expected = IllegalArgumentException.class)
  public void testFormatAmountScale_ScaleGreaterThan7() {
    BigDecimal value = new BigDecimal("3.45678901");
    Operation.formatAmountScale(value);
  }

  @Test
  public void testFormatAmountScale_LargestValue() {
    BigDecimal max = new BigDecimal(BigInteger.ONE.shiftLeft(256).subtract(BigInteger.ONE));
    assertEquals(max.setScale(7), Operation.formatAmountScale(max));
    assertEquals(max.negate().setScale(7), Operation.formatAmountScale(max.negate()));
  }

  @Test
  public void testFormatAmountScale_ValueTooLarge() {
    BigDecimal tooLarge = new BigDecimal(BigInteger.ONE.shiftLeft(256));
    for (BigDecimal value :
        Arrays.asList(
            tooLarge,
            tooLarge.negate(),
            tooLarge.subtract(new BigDecimal("0.9999999")),
            new BigDecimal("1e30000000"),
            new BigDecimal("-1e30000000"))) {
      IllegalArgumentException e =
          assertThrows(IllegalArgumentException.class, () -> Operation.formatAmountScale(value));
      assertEquals("The absolute value must be less than or equal to 2^256 - 1", e.getMessage());
    }
  }

  @Test
  public void testOperationsCheckTheirAmounts() {
    BigDecimal one = BigDecimal.ONE;
    Map<String, Consumer<BigDecimal>> setters = new LinkedHashMap<>();
    setters.put("ChangeTrust.limit", v -> ChangeTrustOperation.builder().limit(v));
    setters.put("Clawback.amount", v -> ClawbackOperation.builder().amount(v));
    setters.put(
        "CreateAccount.startingBalance", v -> CreateAccountOperation.builder().startingBalance(v));
    setters.put(
        "CreateClaimableBalance.amount", v -> CreateClaimableBalanceOperation.builder().amount(v));
    setters.put(
        "CreatePassiveSellOffer.amount", v -> CreatePassiveSellOfferOperation.builder().amount(v));
    setters.put("ManageBuyOffer.amount", v -> ManageBuyOfferOperation.builder().amount(v));
    setters.put("ManageSellOffer.amount", v -> ManageSellOfferOperation.builder().amount(v));
    setters.put("Payment.amount", v -> PaymentOperation.builder().amount(v));
    setters.put(
        "PathPaymentStrictReceive.sendMax",
        v -> PathPaymentStrictReceiveOperation.builder().sendMax(v));
    setters.put(
        "PathPaymentStrictReceive.destAmount",
        v -> PathPaymentStrictReceiveOperation.builder().destAmount(v));
    setters.put(
        "PathPaymentStrictSend.sendAmount",
        v -> PathPaymentStrictSendOperation.builder().sendAmount(v));
    setters.put(
        "PathPaymentStrictSend.destMin", v -> PathPaymentStrictSendOperation.builder().destMin(v));
    setters.put(
        "LiquidityPoolDeposit.maxAmountA",
        v -> LiquidityPoolDepositOperation.builder().maxAmountA(v));
    setters.put(
        "LiquidityPoolDeposit.maxAmountB",
        v -> LiquidityPoolDepositOperation.builder().maxAmountB(v));
    setters.put("new LiquidityPoolDeposit, maxAmountA", v -> poolDeposit(v, one));
    setters.put("new LiquidityPoolDeposit, maxAmountB", v -> poolDeposit(one, v));
    setters.put(
        "LiquidityPoolWithdraw.amount", v -> LiquidityPoolWithdrawOperation.builder().amount(v));
    setters.put(
        "LiquidityPoolWithdraw.minAmountA",
        v -> LiquidityPoolWithdrawOperation.builder().minAmountA(v));
    setters.put(
        "LiquidityPoolWithdraw.minAmountB",
        v -> LiquidityPoolWithdrawOperation.builder().minAmountB(v));
    setters.put("new LiquidityPoolWithdraw, amount", v -> poolWithdraw(one, one, v));
    setters.put("new LiquidityPoolWithdraw, minAmountA", v -> poolWithdraw(v, one, one));
    setters.put("new LiquidityPoolWithdraw, minAmountB", v -> poolWithdraw(one, v, one));

    for (Map.Entry<String, Consumer<BigDecimal>> setter : setters.entrySet()) {
      setter.getValue().accept(one);
      for (String amount : new String[] {"1e1000", "0.00000001"}) {
        assertThrows(
            setter.getKey() + " accepts " + amount,
            IllegalArgumentException.class,
            () -> setter.getValue().accept(new BigDecimal(amount)));
      }
    }
  }

  @Test
  public void testOperationEqualsTheOneDecodedFromItsXdr() {
    BigDecimal one = BigDecimal.ONE;
    for (Operation operation :
        Arrays.asList(
            PathPaymentStrictReceiveOperation.builder()
                .sendAsset(XLM)
                .sendMax(one)
                .destination(ACCOUNT_ID)
                .destAsset(USD)
                .destAmount(one)
                .build(),
            poolDeposit(one, one),
            poolWithdraw(one, one, one))) {
      assertEquals(operation, Operation.fromXdr(operation.toXdr()));
    }
  }

  @Test
  public void testFormatAmountScale_ScaleZero() {
    BigDecimal value = new BigDecimal("5");
    BigDecimal expected = new BigDecimal("5.0000000");
    BigDecimal actual = Operation.formatAmountScale(value);
    assertEquals(expected, actual);
  }

  @Test
  public void testFormatAmountScale_ScaleNegative() {
    BigDecimal value = new BigDecimal("100");
    BigDecimal expected = new BigDecimal("100.0000000");
    BigDecimal actual = Operation.formatAmountScale(value);
    assertEquals(expected, actual);
  }

  private static Operation poolDeposit(BigDecimal maxAmountA, BigDecimal maxAmountB) {
    Price price = new Price(1, 1);
    return new LiquidityPoolDepositOperation(XLM, maxAmountA, USD, maxAmountB, price, price);
  }

  private static Operation poolWithdraw(
      BigDecimal minAmountA, BigDecimal minAmountB, BigDecimal amount) {
    return new LiquidityPoolWithdrawOperation(XLM, minAmountA, USD, minAmountB, amount);
  }
}
