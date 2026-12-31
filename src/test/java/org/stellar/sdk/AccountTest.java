package org.stellar.sdk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.fail;

import org.junit.Test;
import org.stellar.sdk.operations.BumpSequenceOperation;

public class AccountTest {
  @Test
  public void testNullArguments() {
    try {
      new Account(null, 10L);
      fail();
    } catch (NullPointerException e) {
    }

    try {
      KeyPair random = KeyPair.random();
      new Account(random.getAccountId(), null);
      fail();
    } catch (NullPointerException e) {
    }
  }

  @Test
  public void testGetIncrementedSequenceNumber() {
    KeyPair random = KeyPair.random();
    Account account = new Account(random.getAccountId(), 100L);
    Long incremented;
    incremented = account.getIncrementedSequenceNumber();
    assertEquals(Long.valueOf(100L), account.getSequenceNumber());
    assertEquals(Long.valueOf(101L), incremented);
    incremented = account.getIncrementedSequenceNumber();
    assertEquals(Long.valueOf(100L), account.getSequenceNumber());
    assertEquals(Long.valueOf(101L), incremented);
  }

  @Test
  public void testIncrementSequenceNumber() {
    KeyPair random = KeyPair.random();
    Account account = new Account(random.getAccountId(), 100L);
    account.incrementSequenceNumber();
    assertEquals(account.getSequenceNumber(), Long.valueOf(101L));
  }

  @Test
  public void testGetters() {
    KeyPair keypair = KeyPair.random();
    Account account = new Account(keypair.getAccountId(), 100L);
    assertEquals(account.getKeyPair().getAccountId(), keypair.getAccountId());
    assertEquals(account.getAccountId(), keypair.getAccountId());
    assertEquals(account.getSequenceNumber(), Long.valueOf(100L));
  }

  @Test
  public void testSequenceNumberDoesNotWrap() {
    Account account = new Account(KeyPair.random().getAccountId(), Long.MAX_VALUE);
    assertThrows(ArithmeticException.class, account::getIncrementedSequenceNumber);
    assertThrows(ArithmeticException.class, account::incrementSequenceNumber);
    TransactionBuilder builder =
        new TransactionBuilder(account, Network.TESTNET)
            .setBaseFee(100)
            .setTimeout(300)
            .addOperation(BumpSequenceOperation.builder().bumpTo(5L).build());
    assertThrows(ArithmeticException.class, builder::build);
    assertEquals(Long.valueOf(Long.MAX_VALUE), account.getSequenceNumber());
  }
}
