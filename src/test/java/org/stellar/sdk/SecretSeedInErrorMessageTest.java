package org.stellar.sdk;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.stellar.sdk.operations.ClaimClaimableBalanceOperation;
import org.stellar.sdk.operations.ClawbackClaimableBalanceOperation;
import org.stellar.sdk.operations.RevokeClaimableBalanceSponsorshipOperation;
import org.stellar.sdk.scval.Scv;

/**
 * Error messages end up in logs, so a method that rejects a key, address or ID must not repeat it:
 * it may be a secret seed passed by mistake.
 */
public class SecretSeedInErrorMessageTest {
  private static final String SEED = new String(KeyPair.random().getSecretSeed());

  @Test
  public void testRejectedBytesAreNotInTheMessage() {
    // The 56 characters of a seed pass for the length of a signed payload, so four of them are read
    // as the length of the payload in it.
    byte[] seed = SEED.getBytes(StandardCharsets.US_ASCII);
    for (ThrowingRunnable call :
        Arrays.<ThrowingRunnable>asList(
            () -> StrKey.encodeSignedPayload(seed),
            () -> SignerKey.fromEd25519SignedPayload(seed))) {
      IllegalArgumentException e = assertThrows(IllegalArgumentException.class, call);
      assertEquals(
          "Invalid Ed25519 Signed Payload Key, payload length must be between 1 and 64",
          e.getMessage());
    }
  }

  @Test
  public void testRejectedArgumentIsNotInTheMessage() throws IOException {
    KeyPair server = KeyPair.random();
    String accountId = KeyPair.random().getAccountId();
    String contractId = StrKey.encodeContract(new byte[32]);
    TimeBounds timeBounds = new TimeBounds(0, 1);
    TransactionBuilder transactionBuilder =
        new TransactionBuilder(new Account(accountId, 1L), Network.TESTNET);

    try (SorobanServer rpc = new SorobanServer("http://localhost")) {
      Map<String, ThrowingRunnable> calls = new LinkedHashMap<>();
      calls.put("SignerKey", () -> SignerKey.fromEncodedSignerKey(SEED));
      calls.put("Asset", () -> Asset.create(SEED));
      calls.put("Asset with a code", () -> Asset.create("USD:" + SEED));
      calls.put("AssetTypeCreditAlphaNum4", () -> new AssetTypeCreditAlphaNum4("USD", SEED));
      calls.put("AssetTypeCreditAlphaNum12", () -> new AssetTypeCreditAlphaNum12("USDUSD", SEED));
      calls.put(
          "getContractData",
          () -> rpc.getContractData(SEED, Scv.toVoid(), SorobanServer.Durability.PERSISTENT));
      calls.put("getContractWasm", () -> rpc.getContractWasm(SEED));
      calls.put(
          "getSACBalance", () -> rpc.getSACBalance(SEED, new AssetTypeNative(), Network.TESTNET));
      calls.put(
          "buildRestoreAssetBalanceEntryTransaction",
          () ->
              transactionBuilder.buildRestoreAssetBalanceEntryTransaction(
                  SEED, new AssetTypeNative(), null));
      calls.put(
          "SEP-10 clientAccountId",
          () ->
              Sep10Challenge.newChallenge(
                  server, Network.TESTNET, SEED, "example.com", "example.com", timeBounds));
      calls.put(
          "SEP-10 clientSigningKey",
          () ->
              Sep10Challenge.newChallenge(
                  server,
                  Network.TESTNET,
                  accountId,
                  "example.com",
                  "example.com",
                  timeBounds,
                  "client.example.com",
                  SEED));
      String challenge =
          Sep10Challenge.newChallenge(
                  server, Network.TESTNET, accountId, "example.com", "example.com", timeBounds)
              .toEnvelopeXdrBase64();
      calls.put(
          "SEP-10 serverAccountId",
          () ->
              Sep10Challenge.readChallengeTransaction(
                  challenge, SEED, Network.TESTNET, "example.com", "example.com"));
      calls.put(
          "SEP-45 clientContractId",
          () ->
              Sep45Challenge.buildChallengeAuthorizationEntries(
                  rpc,
                  server,
                  SEED,
                  "example.com",
                  "example.com",
                  contractId,
                  Network.TESTNET,
                  null,
                  null));
      calls.put(
          "SEP-45 webAuthContractId when building",
          () ->
              Sep45Challenge.buildChallengeAuthorizationEntries(
                  rpc,
                  server,
                  contractId,
                  "example.com",
                  "example.com",
                  SEED,
                  Network.TESTNET,
                  null,
                  null));
      calls.put(
          "SEP-45 serverAccountId",
          () ->
              Sep45Challenge.readChallengeAuthorizationEntries(
                  "", SEED, contractId, "example.com", "example.com"));
      calls.put(
          "SEP-45 webAuthContractId when reading",
          () ->
              Sep45Challenge.readChallengeAuthorizationEntries(
                  "", accountId, SEED, "example.com", "example.com"));
      calls.put("hexToBytes", () -> Util.hexToBytes(SEED));
      calls.put("hexToBytes with an odd length", () -> Util.hexToBytes(SEED + "0"));
      calls.put(
          "ClaimClaimableBalanceOperation",
          () -> ClaimClaimableBalanceOperation.builder().balanceId(SEED));
      calls.put(
          "ClawbackClaimableBalanceOperation",
          () -> ClawbackClaimableBalanceOperation.builder().balanceId(SEED));
      calls.put(
          "RevokeClaimableBalanceSponsorshipOperation",
          () -> RevokeClaimableBalanceSponsorshipOperation.builder().balanceId(SEED));

      for (Map.Entry<String, ThrowingRunnable> call : calls.entrySet()) {
        Throwable e = assertThrows(call.getKey(), RuntimeException.class, call.getValue());
        for (; e != null; e = e.getCause()) {
          // Compare in upper case, since some methods convert their input to lower case first.
          String message = String.valueOf(e.getMessage()).toUpperCase(Locale.ROOT);
          assertFalse(call.getKey() + ": " + e.getMessage(), message.contains(SEED));
        }
      }
    }
  }
}
