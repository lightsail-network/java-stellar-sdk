package org.stellar.sdk;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.Closeable;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.jetbrains.annotations.Nullable;
import org.stellar.sdk.contract.ContractInfo;
import org.stellar.sdk.contract.ContractMeta;
import org.stellar.sdk.contract.ContractSpec;
import org.stellar.sdk.contract.exception.ContractCodeNotFoundException;
import org.stellar.sdk.contract.exception.ContractInstanceNotFoundException;
import org.stellar.sdk.contract.exception.ContractWasmRetrievalException;
import org.stellar.sdk.contract.exception.ExternalRefNotFoundException;
import org.stellar.sdk.contract.exception.StellarAssetContractHasNoWasmException;
import org.stellar.sdk.exception.AccountNotFoundException;
import org.stellar.sdk.exception.ConnectionErrorException;
import org.stellar.sdk.exception.PrepareTransactionException;
import org.stellar.sdk.exception.RequestTimeoutException;
import org.stellar.sdk.exception.SorobanRpcException;
import org.stellar.sdk.operations.InvokeHostFunctionOperation;
import org.stellar.sdk.operations.Operation;
import org.stellar.sdk.requests.ClientIdentificationInterceptor;
import org.stellar.sdk.requests.ResponseHandler;
import org.stellar.sdk.requests.sorobanrpc.GetEventsRequest;
import org.stellar.sdk.requests.sorobanrpc.GetLedgerEntriesRequest;
import org.stellar.sdk.requests.sorobanrpc.GetLedgersRequest;
import org.stellar.sdk.requests.sorobanrpc.GetTransactionRequest;
import org.stellar.sdk.requests.sorobanrpc.GetTransactionsRequest;
import org.stellar.sdk.requests.sorobanrpc.SendTransactionRequest;
import org.stellar.sdk.requests.sorobanrpc.SimulateTransactionRequest;
import org.stellar.sdk.requests.sorobanrpc.SorobanRpcRequest;
import org.stellar.sdk.responses.sorobanrpc.GetEventsResponse;
import org.stellar.sdk.responses.sorobanrpc.GetFeeStatsResponse;
import org.stellar.sdk.responses.sorobanrpc.GetHealthResponse;
import org.stellar.sdk.responses.sorobanrpc.GetLatestLedgerResponse;
import org.stellar.sdk.responses.sorobanrpc.GetLedgerEntriesResponse;
import org.stellar.sdk.responses.sorobanrpc.GetLedgersResponse;
import org.stellar.sdk.responses.sorobanrpc.GetNetworkResponse;
import org.stellar.sdk.responses.sorobanrpc.GetSACBalanceResponse;
import org.stellar.sdk.responses.sorobanrpc.GetTransactionResponse;
import org.stellar.sdk.responses.sorobanrpc.GetTransactionsResponse;
import org.stellar.sdk.responses.sorobanrpc.GetVersionInfoResponse;
import org.stellar.sdk.responses.sorobanrpc.SendTransactionResponse;
import org.stellar.sdk.responses.sorobanrpc.SimulateTransactionResponse;
import org.stellar.sdk.responses.sorobanrpc.SorobanRpcResponse;
import org.stellar.sdk.scval.Scv;
import org.stellar.sdk.xdr.ContractCodeEntry;
import org.stellar.sdk.xdr.ContractDataDurability;
import org.stellar.sdk.xdr.ContractExecutable;
import org.stellar.sdk.xdr.ContractExecutableExternalRef;
import org.stellar.sdk.xdr.ContractExecutableType;
import org.stellar.sdk.xdr.Hash;
import org.stellar.sdk.xdr.LedgerEntry;
import org.stellar.sdk.xdr.LedgerEntryType;
import org.stellar.sdk.xdr.LedgerKey;
import org.stellar.sdk.xdr.SCAddress;
import org.stellar.sdk.xdr.SCAddressType;
import org.stellar.sdk.xdr.SCContractInstance;
import org.stellar.sdk.xdr.SCMapEntry;
import org.stellar.sdk.xdr.SCVal;
import org.stellar.sdk.xdr.SCValType;
import org.stellar.sdk.xdr.SorobanAuthorizationEntry;
import org.stellar.sdk.xdr.SorobanTransactionData;

/**
 * Main class used to connect to the Stellar RPC (formerly Soroban-RPC) instance and exposes an
 * interface for requests to that instance.
 */
public class SorobanServer implements Closeable {
  private static final int SUBMIT_TRANSACTION_TIMEOUT = 60; // seconds
  private static final int CONNECT_TIMEOUT = 10; // seconds
  private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json");
  private final HttpUrl serverURI;
  private final OkHttpClient httpClient;
  private final Gson gson = new Gson();

  /**
   * Creates a new SorobanServer instance.
   *
   * @param serverURI The URI of the Stellar RPC instance to connect to.
   */
  public SorobanServer(String serverURI) {
    this(
        serverURI,
        new OkHttpClient.Builder()
            .addInterceptor(new ClientIdentificationInterceptor())
            .connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(SUBMIT_TRANSACTION_TIMEOUT, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build());
  }

  /**
   * Creates a new SorobanServer instance.
   *
   * @param serverURI The URI of the Stellar RPC instance to connect to.
   * @param httpClient The {@link OkHttpClient} instance to use for requests.
   */
  public SorobanServer(String serverURI, OkHttpClient httpClient) {
    this.serverURI = HttpUrl.parse(serverURI);
    this.httpClient = httpClient;
  }

  /**
   * Fetch a minimal set of current info about a Stellar account. Needed to get the current sequence
   * number for the account, so you can build a successful transaction with {@link
   * TransactionBuilder}.
   *
   * @param address The address of the account to load, muxed accounts are supported.
   * @return An {@link Account} object containing the sequence number and current state of the
   *     account.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws AccountNotFoundException If the account does not exist on the network. You may need to
   *     fund it first.
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  public TransactionBuilderAccount getAccount(String address) {
    MuxedAccount muxedAccount = new MuxedAccount(address);
    LedgerKey.LedgerKeyAccount ledgerKeyAccount =
        LedgerKey.LedgerKeyAccount.builder()
            .accountID(KeyPair.fromAccountId(muxedAccount.getAccountId()).getXdrAccountId())
            .build();
    LedgerKey ledgerKey =
        LedgerKey.builder().account(ledgerKeyAccount).discriminant(LedgerEntryType.ACCOUNT).build();
    GetLedgerEntriesResponse getLedgerEntriesResponse =
        this.getLedgerEntries(Collections.singleton(ledgerKey));
    List<GetLedgerEntriesResponse.LedgerEntryResult> entries =
        getLedgerEntriesResponse.getEntries();
    if (entries == null || entries.isEmpty()) {
      throw new AccountNotFoundException(muxedAccount.getAccountId());
    }
    LedgerEntry.LedgerEntryData ledgerEntryData;
    try {
      ledgerEntryData = LedgerEntry.LedgerEntryData.fromXdrBase64(entries.get(0).getXdr());
    } catch (IOException e) {
      throw new IllegalArgumentException("Invalid ledgerEntryData: " + entries.get(0).getXdr(), e);
    }
    long sequence = ledgerEntryData.getAccount().getSeqNum().getSequenceNumber().getInt64();
    return new Account(address, sequence);
  }

  /**
   * General node health check.
   *
   * @return A {@link GetHealthResponse} object containing the health check result.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getHealth"
   *     target="_blank">getHealth documentation</a>
   */
  public GetHealthResponse getHealth() {
    return this.<Void, GetHealthResponse>sendRequest(
        "getHealth", null, new TypeToken<SorobanRpcResponse<GetHealthResponse>>() {});
  }

  /**
   * Get statistics for charged inclusion fees.
   *
   * @return A {@link GetFeeStatsResponse} object containing the fee stats.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getFeeStats"
   *     target="_blank">getFeeStats documentation</a>
   */
  public GetFeeStatsResponse getFeeStats() {
    return this.<Void, GetFeeStatsResponse>sendRequest(
        "getFeeStats", null, new TypeToken<SorobanRpcResponse<GetFeeStatsResponse>>() {});
  }

  /**
   * Reads the current value of contract data ledger entries directly.
   *
   * @param contractId The contract ID containing the data to load.
   * @param key The key of the contract data to load.
   * @param durability The "durability keyspace" that this ledger key belongs to, which is either
   *     {@link Durability#TEMPORARY} or {@link Durability#PERSISTENT}.
   * @return A {@link GetLedgerEntriesResponse.LedgerEntryResult} object containing the ledger entry
   *     result.
   * @throws IllegalArgumentException If {@code contractId} is not a contract address ({@code
   *     C...}), or {@code key} contains a muxed address ({@code M...} or {@code W...}).
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  public Optional<GetLedgerEntriesResponse.LedgerEntryResult> getContractData(
      String contractId, SCVal key, Durability durability) {
    if (!StrKey.isValidContract(contractId)) {
      throw new IllegalArgumentException("Invalid contract ID, expected a C... address");
    }
    if (containsMuxedAddress(key)) {
      // The host rejects muxed addresses anywhere in a storage key, so no such entry can exist.
      throw new IllegalArgumentException(
          "Contract data keys cannot contain muxed addresses (M... or W...)");
    }

    ContractDataDurability contractDataDurability;
    switch (durability) {
      case TEMPORARY:
        contractDataDurability = ContractDataDurability.TEMPORARY;
        break;
      case PERSISTENT:
        contractDataDurability = ContractDataDurability.PERSISTENT;
        break;
      default:
        throw new IllegalArgumentException("Invalid durability: " + durability);
    }

    Address address = new Address(contractId);
    LedgerKey.LedgerKeyContractData ledgerKeyContractData =
        LedgerKey.LedgerKeyContractData.builder()
            .contract(address.toSCAddress())
            .key(key)
            .durability(contractDataDurability)
            .build();
    LedgerKey ledgerKey =
        LedgerKey.builder()
            .discriminant(LedgerEntryType.CONTRACT_DATA)
            .contractData(ledgerKeyContractData)
            .build();
    GetLedgerEntriesResponse getLedgerEntriesResponse =
        this.getLedgerEntries(Collections.singleton(ledgerKey));
    List<GetLedgerEntriesResponse.LedgerEntryResult> entries =
        getLedgerEntriesResponse.getEntries();
    if (entries == null || entries.isEmpty()) {
      return Optional.empty();
    }
    GetLedgerEntriesResponse.LedgerEntryResult result = entries.get(0);
    return Optional.of(result);
  }

  /**
   * Reads the current value of ledger entries directly.
   *
   * <p>Allows you to directly inspect the current state of contracts, contract's code, or any other
   * ledger entries.
   *
   * @param keys The key of the contract data to load, at least one key must be provided.
   * @return A {@link GetLedgerEntriesResponse} object containing the current values.
   * @throws IllegalArgumentException If the keys collection is empty or invalid.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getLedgerEntries"
   *     target="_blank">getLedgerEntries documentation</a>
   */
  public GetLedgerEntriesResponse getLedgerEntries(Collection<LedgerKey> keys) {
    if (keys.isEmpty()) {
      throw new IllegalArgumentException("At least one key must be provided.");
    }

    List<String> xdrKeys = new ArrayList<>(keys.size());
    for (LedgerKey key : keys) {
      String xdrBase64;
      try {
        xdrBase64 = key.toXdrBase64();
      } catch (IOException e) {
        throw new IllegalArgumentException("Invalid ledgerKey: " + key, e);
      }
      xdrKeys.add(xdrBase64);
    }
    GetLedgerEntriesRequest params = new GetLedgerEntriesRequest(xdrKeys);
    return this.sendRequest(
        "getLedgerEntries",
        params,
        new TypeToken<SorobanRpcResponse<GetLedgerEntriesResponse>>() {});
  }

  /**
   * Fetch the details of a submitted transaction.
   *
   * <p>When submitting a transaction, client should poll this to tell when the transaction has
   * completed.
   *
   * @param hash The hash of the transaction to check. Encoded as a hex string.
   * @return A {@link GetTransactionResponse} object containing the transaction status, result, and
   *     other details.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getTransaction"
   *     target="_blank">getTransaction documentation</a>
   */
  public GetTransactionResponse getTransaction(String hash) {
    GetTransactionRequest params = new GetTransactionRequest(hash);
    return this.sendRequest(
        "getTransaction", params, new TypeToken<SorobanRpcResponse<GetTransactionResponse>>() {});
  }

  /**
   * An alias for {@link #pollTransaction(String, int, SleepStrategy)} with default parameters,
   * which {@code maxAttempts} is set to 30, and the sleep strategy is set to a default strategy
   * that sleeps for 1 second between attempts.
   *
   * @param hash The hash of the transaction to poll for.
   * @return A {@link GetTransactionResponse} object after a "found" response, (which may be success
   *     or failure) or the last response obtained after polling the maximum number of specified
   *     attempts.
   * @throws InterruptedException If the thread is interrupted while sleeping between attempts.
   */
  public GetTransactionResponse pollTransaction(String hash) throws InterruptedException {
    return pollTransaction(
        hash,
        30,
        attempt -> {
          return 1_000L;
        });
  }

  /**
   * Polls the transaction status until it is completed or the maximum number of attempts is
   * reached.
   *
   * <p>After submitting a transaction, clients can use this to poll for transaction completion and
   * return a definitive state of success or failure.
   *
   * @param hash The hash of the transaction to poll for.
   * @param maxAttempts The number of attempts to make before returning the last-seen status.
   * @param sleepStrategy A strategy to determine the sleep duration between attempts. It should
   *     take the current attempt number and return the sleep duration in milliseconds.
   * @return A {@link GetTransactionResponse} object after a "found" response, (which may be success
   *     or failure) or the last response obtained after polling the maximum number of specified
   *     attempts.
   * @throws IllegalArgumentException If maxAttempts is less than or equal to 0.
   * @throws InterruptedException If the thread is interrupted while sleeping between attempts.
   */
  public GetTransactionResponse pollTransaction(
      String hash, int maxAttempts, SleepStrategy sleepStrategy) throws InterruptedException {
    if (maxAttempts <= 0) {
      throw new IllegalArgumentException("maxAttempts must be greater than 0");
    }

    int attempts = 0;
    GetTransactionResponse getTransactionResponse = null;
    while (attempts < maxAttempts) {
      getTransactionResponse = getTransaction(hash);
      if (!GetTransactionResponse.GetTransactionStatus.NOT_FOUND.equals(
          getTransactionResponse.getStatus())) {
        return getTransactionResponse;
      }
      attempts++;
      TimeUnit.MILLISECONDS.sleep(sleepStrategy.apply(attempts));
    }
    return getTransactionResponse;
  }

  /**
   * Gets a detailed list of transactions starting from the user specified starting point that you
   * can paginate as long as the pages fall within the history retention of their corresponding RPC
   * provider.
   *
   * @param getTransactionsRequest The {@link GetTransactionsRequest} to use for the request.
   * @return A {@link GetTransactionsResponse} object containing the transactions that match the
   *     request.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getTransactions"
   *     target="_blank">getTransactions documentation</a>
   */
  public GetTransactionsResponse getTransactions(GetTransactionsRequest getTransactionsRequest) {
    return this.sendRequest(
        "getTransactions",
        getTransactionsRequest,
        new TypeToken<SorobanRpcResponse<GetTransactionsResponse>>() {});
  }

  /**
   * Gets a detailed list of ledgers starting from the user specified starting point that you can
   * paginate as long as the pages fall within the history retention of their corresponding RPC
   * provider.
   *
   * @param getLedgersRequest The {@link GetLedgersRequest} to use for the request.
   * @return A {@link GetLedgersResponse} object containing the ledgers that match the request.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getLedgers"
   *     target="_blank">getLedgers documentation</a>
   */
  public GetLedgersResponse getLedgers(GetLedgersRequest getLedgersRequest) {
    return this.sendRequest(
        "getLedgers",
        getLedgersRequest,
        new TypeToken<SorobanRpcResponse<GetLedgersResponse>>() {});
  }

  /**
   * Fetches all events that match the given {@link GetEventsRequest}.
   *
   * @param getEventsRequest The {@link GetEventsRequest} to use for the request.
   * @return A {@link GetEventsResponse} object containing the events that match the request.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getEvents"
   *     target="_blank">getEvents documentation</a>
   */
  public GetEventsResponse getEvents(GetEventsRequest getEventsRequest) {
    return this.sendRequest(
        "getEvents", getEventsRequest, new TypeToken<SorobanRpcResponse<GetEventsResponse>>() {});
  }

  /**
   * Fetches version information about the RPC and Captive core.
   *
   * @return A {@link GetVersionInfoResponse} object containing the version information.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getVersionInfo"
   *     target="_blank">getVersionInfo documentation</a>
   */
  public GetVersionInfoResponse getVersionInfo() {
    return this.<Void, GetVersionInfoResponse>sendRequest(
        "getVersionInfo", null, new TypeToken<SorobanRpcResponse<GetVersionInfoResponse>>() {});
  }

  /**
   * Fetches metadata about the network which Stellar RPC is connected to.
   *
   * @return A {@link GetNetworkResponse} object containing the network metadata.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getNetwork"
   *     target="_blank">getNetwork documentation</a>
   */
  public GetNetworkResponse getNetwork() {
    return this.<Void, GetNetworkResponse>sendRequest(
        "getNetwork", null, new TypeToken<SorobanRpcResponse<GetNetworkResponse>>() {});
  }

  /**
   * Fetches the latest ledger meta info from network which Stellar RPC is connected to.
   *
   * @return A {@link GetLatestLedgerResponse} object containing the latest ledger meta info.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/getLatestLedger"
   *     target="_blank">getLatestLedger documentation</a>
   */
  public GetLatestLedgerResponse getLatestLedger() {
    return this.<Void, GetLatestLedgerResponse>sendRequest(
        "getLatestLedger", null, new TypeToken<SorobanRpcResponse<GetLatestLedgerResponse>>() {});
  }

  /**
   * Submit a trial contract invocation to get back return values, expected ledger footprint,
   * expected authorizations, and expected costs.
   *
   * @param transaction The transaction to simulate. It should include exactly one operation, which
   *     must be one of {@link InvokeHostFunctionOperation}, {@link
   *     org.stellar.sdk.operations.ExtendFootprintTTLOperation}, or {@link
   *     org.stellar.sdk.operations.RestoreFootprintOperation}. Any provided footprint will be
   *     ignored.
   * @param resourceConfig Additional resource include in the simulation.
   * @param authMode Explicitly allows users to opt-in to non-root authorization in recording mode.
   * @param useUpgradedAuth Whether simulation records {@code ADDRESS_V2} ("upgraded") authorization
   *     credentials (CAP-71) instead of the legacy {@code ADDRESS} credentials. Defaults to {@code
   *     true} in the shorter overloads; pass {@code false} to ask for the legacy format. It only
   *     affects the recording auth modes. Maps to the {@code useUpgradedAuth} flag introduced in
   *     Stellar RPC v27.1.0; older RPC servers silently ignore it. This flag is transitional: once
   *     the network returns {@code ADDRESS_V2} credentials by default (protocol 28), it becomes a
   *     no-op — do not rely on passing {@code false} to keep receiving the legacy format.
   * @return A {@link SimulateTransactionResponse} object containing the cost, footprint,
   *     result/auth requirements (if applicable), and error of the transaction.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/simulateTransaction"
   *     target="_blank">simulateTransaction documentation</a>
   */
  public SimulateTransactionResponse simulateTransaction(
      Transaction transaction,
      @Nullable SimulateTransactionRequest.ResourceConfig resourceConfig,
      @Nullable SimulateTransactionRequest.AuthMode authMode,
      boolean useUpgradedAuth) {
    // TODO: In the future, it may be necessary to consider FeeBumpTransaction.
    SimulateTransactionRequest params =
        new SimulateTransactionRequest(
            transaction.toEnvelopeXdrBase64(), resourceConfig, authMode, useUpgradedAuth);
    return this.sendRequest(
        "simulateTransaction",
        params,
        new TypeToken<SorobanRpcResponse<SimulateTransactionResponse>>() {});
  }

  /**
   * An alias for {@link #simulateTransaction(Transaction,
   * SimulateTransactionRequest.ResourceConfig, SimulateTransactionRequest.AuthMode, boolean)} with
   * {@code useUpgradedAuth} enabled, so simulation records {@code ADDRESS_V2} (CAP-71) credentials.
   *
   * @param transaction The transaction to simulate.
   * @param resourceConfig Additional resource include in the simulation.
   * @param authMode Explicitly allows users to opt-in to non-root authorization in recording mode.
   * @return A {@link SimulateTransactionResponse} object containing the simulation result.
   */
  public SimulateTransactionResponse simulateTransaction(
      Transaction transaction,
      @Nullable SimulateTransactionRequest.ResourceConfig resourceConfig,
      @Nullable SimulateTransactionRequest.AuthMode authMode) {
    return simulateTransaction(transaction, resourceConfig, authMode, true);
  }

  /**
   * An alias for {@link #simulateTransaction(Transaction,
   * SimulateTransactionRequest.ResourceConfig, SimulateTransactionRequest.AuthMode)} with no
   * resource leeway, and no auth mode set.
   *
   * @param transaction The transaction to simulate.
   * @return A {@link SimulateTransactionResponse} object containing the simulation result.
   */
  public SimulateTransactionResponse simulateTransaction(Transaction transaction) {
    return simulateTransaction(transaction, null, null);
  }

  /**
   * Submit a trial contract invocation, first run a simulation of the contract invocation as
   * defined on the incoming transaction, and apply the results to a new copy of the transaction
   * which is then returned. Setting the ledger footprint and authorization, so the resulting
   * transaction is ready for signing and sending.
   *
   * <p>The returned transaction will also have an updated fee that is the sum of fee set on
   * incoming transaction with the contract resource fees estimated from simulation. It is advisable
   * to check the fee on returned transaction and validate or take appropriate measures for
   * interaction with user to confirm it is acceptable.
   *
   * <p>You can call the {@link SorobanServer#simulateTransaction} method directly first if you want
   * to inspect estimated fees for a given transaction in detail first, if that is of importance.
   *
   * <p>The underlying simulation records {@code ADDRESS_V2} (CAP-71) authorization credentials; use
   * {@link #prepareTransaction(Transaction, boolean)} to ask for the legacy {@code ADDRESS}
   * credentials.
   *
   * @param transaction The transaction to prepare. It should include exactly one operation, which
   *     must be one of {@link InvokeHostFunctionOperation}, {@link
   *     org.stellar.sdk.operations.ExtendFootprintTTLOperation}, or {@link
   *     org.stellar.sdk.operations.RestoreFootprintOperation}. Any provided footprint will be
   *     ignored. You can use {@link Transaction#isSorobanTransaction()} to check if a transaction
   *     is a Soroban transaction. Any provided footprint will be overwritten. However, if your
   *     operation has existing auth entries, they will be preferred over ALL auth entries from the
   *     simulation. In other words, if you include auth entries, you don't care about the auth
   *     returned from the simulation. Other fields (footprint, etc.) will be filled as normal.
   * @return Returns a copy of the {@link Transaction}, with the expected authorizations (in the
   *     case of invocation) and ledger footprint added. The transaction fee will also automatically
   *     be padded with the contract's minimum resource fees discovered from the simulation.
   * @throws PrepareTransactionException If preparing the transaction fails.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  public Transaction prepareTransaction(Transaction transaction) {
    return prepareTransaction(transaction, true);
  }

  /**
   * Submit a trial contract invocation, first run a simulation of the contract invocation as
   * defined on the incoming transaction, and apply the results to a new copy of the transaction
   * which is then returned.
   *
   * <p>Same as {@link #prepareTransaction(Transaction)}, but lets you choose the authorization
   * credential format recorded by the underlying simulation.
   *
   * @param transaction The transaction to prepare, see {@link #prepareTransaction(Transaction)}.
   * @param useUpgradedAuth Whether the underlying simulation records {@code ADDRESS_V2}
   *     ("upgraded") authorization credentials (CAP-71) instead of the legacy {@code ADDRESS}
   *     credentials. Pass {@code false} to ask for the legacy format. It only affects the recording
   *     auth modes. This flag is transitional: once the network returns {@code ADDRESS_V2}
   *     credentials by default (protocol 28), it becomes a no-op.
   * @return Returns a copy of the {@link Transaction}, with the expected authorizations (in the
   *     case of invocation) and ledger footprint added. The transaction fee will also automatically
   *     be padded with the contract's minimum resource fees discovered from the simulation.
   * @throws PrepareTransactionException If preparing the transaction fails.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  public Transaction prepareTransaction(Transaction transaction, boolean useUpgradedAuth) {
    SimulateTransactionResponse simulateTransactionResponse =
        simulateTransaction(transaction, null, null, useUpgradedAuth);
    return prepareTransaction(transaction, simulateTransactionResponse);
  }

  /**
   * Prepare the transaction using the simulateTransaction obtained by the user in advance, apply
   * the simulateTransaction results to a new copy of the transaction which is then returned.
   * Setting the ledger footprint and authorization, so the resulting transaction is ready for
   * signing and sending.
   *
   * <p>The returned transaction will also have an updated fee that is the sum of fee set on
   * incoming transaction with the contract resource fees estimated from simulation. It is advisable
   * to check the fee on returned transaction and validate or take appropriate measures for
   * interaction with user to confirm it is acceptable.
   *
   * @param transaction The transaction to prepare. It should include exactly one operation, which
   *     must be one of {@link InvokeHostFunctionOperation}, {@link
   *     org.stellar.sdk.operations.ExtendFootprintTTLOperation}, or {@link
   *     org.stellar.sdk.operations.RestoreFootprintOperation}. Any provided footprint will be
   *     ignored. You can use {@link Transaction#isSorobanTransaction()} to check if a transaction
   *     is a Soroban transaction. Any provided footprint will be overwritten. However, if your
   *     operation has existing auth entries, they will be preferred over ALL auth entries from the
   *     simulation. In other words, if you include auth entries, you don't care about the auth
   *     returned from the simulation. Other fields (footprint, etc.) will be filled as normal.
   * @param simulateTransactionResponse The {@link SimulateTransactionResponse} to use for preparing
   *     the transaction.
   * @return Returns a copy of the {@link Transaction}, with the expected authorizations (in the
   *     case of invocation) and ledger footprint added. The transaction fee will also automatically
   *     be padded with the contract's minimum resource fees discovered from the simulation.
   * @throws PrepareTransactionException If preparing the transaction fails.
   */
  public Transaction prepareTransaction(
      Transaction transaction, SimulateTransactionResponse simulateTransactionResponse) {
    if (simulateTransactionResponse.getError() != null) {
      throw new PrepareTransactionException(
          "simulation transaction failed, the response contains error information.",
          simulateTransactionResponse);
    }
    return assembleTransaction(transaction, simulateTransactionResponse);
  }

  /**
   * Submit a real transaction to the Stellar network. This is the only way to make changes
   * "on-chain". Unlike Horizon, Stellar RPC does not wait for transaction completion. It simply
   * validates the transaction and enqueues it. Clients should call {@link
   * SorobanServer#getTransaction} to learn about transaction's status.
   *
   * @param transaction The transaction to submit.
   * @return A {@link SendTransactionResponse} object containing some details about the transaction
   *     that was submitted.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   * @see <a
   *     href="https://developers.stellar.org/docs/data/apis/rpc/api-reference/methods/sendTransaction"
   *     target="_blank">sendTransaction documentation</a>
   */
  public SendTransactionResponse sendTransaction(Transaction transaction) {
    // TODO: In the future, it may be necessary to consider FeeBumpTransaction.
    SendTransactionRequest params = new SendTransactionRequest(transaction.toEnvelopeXdrBase64());
    return this.sendRequest(
        "sendTransaction", params, new TypeToken<SorobanRpcResponse<SendTransactionResponse>>() {});
  }

  /**
   * Fetches the balance of a specific asset for a contract. This is useful for checking the balance
   * of a contract in a specific asset.
   *
   * @param contractId The contract ID containing the asset balance. Encoded as Stellar Contract
   *     Address. e.g. CAB...
   * @param asset The asset to check the balance for. This should be a valid asset object.
   * @param network The network to use for the asset.
   * @return A {@link GetSACBalanceResponse} which will contain the balance entry details if and
   *     only if the request returned a valid balance ledger entry. If it doesn't, the {@code
   *     balanceEntry} field will not exist.
   * @see <a href="https://developers.stellar.org/docs/tokens/stellar-asset-contract"
   *     target="_blank">Stellar Asset Contract (SAC) documentation</a>
   */
  public GetSACBalanceResponse getSACBalance(String contractId, Asset asset, Network network) {
    if (!StrKey.isValidContract(contractId)) {
      throw new IllegalArgumentException("Invalid contract ID, expected a C... address");
    }

    LedgerKey ledgerKey =
        LedgerKey.builder()
            .discriminant(LedgerEntryType.CONTRACT_DATA)
            .contractData(
                LedgerKey.LedgerKeyContractData.builder()
                    .contract(Scv.toAddress(asset.getContractId(network)).getAddress())
                    .key(
                        Scv.toVec(
                            Arrays.asList(Scv.toSymbol("Balance"), Scv.toAddress(contractId))))
                    .durability(ContractDataDurability.PERSISTENT)
                    .build())
            .build();

    GetLedgerEntriesResponse response = this.getLedgerEntries(Collections.singleton(ledgerKey));

    List<GetLedgerEntriesResponse.LedgerEntryResult> entries = response.getEntries();
    if (entries == null || entries.isEmpty()) {
      return GetSACBalanceResponse.builder().latestLedger(response.getLatestLedger()).build();
    }

    GetLedgerEntriesResponse.LedgerEntryResult entry = entries.get(0);
    LedgerEntry.LedgerEntryData ledgerEntryData =
        Util.parseXdr(entry.getXdr(), LedgerEntry.LedgerEntryData::fromXdrBase64);

    LinkedHashMap<SCVal, SCVal> balanceMap =
        Scv.fromMap(ledgerEntryData.getContractData().getVal());

    return GetSACBalanceResponse.builder()
        .latestLedger(response.getLatestLedger())
        .balanceEntry(
            GetSACBalanceResponse.BalanceEntry.builder()
                .liveUntilLedgerSeq(entry.getLiveUntilLedger())
                .lastModifiedLedgerSeq(entry.getLastModifiedLedger())
                .amount(Scv.fromInt128(balanceMap.get(Scv.toSymbol("amount"))).toString())
                .authorized(Scv.fromBoolean(balanceMap.get(Scv.toSymbol("authorized"))))
                .clawback(Scv.fromBoolean(balanceMap.get(Scv.toSymbol("clawback"))))
                .build())
        .build();
  }

  /**
   * Resolves a <a href="https://stellar.org/protocol/cap-85" target="_blank">CAP-85</a> external
   * executable reference to the Wasm hash it names.
   *
   * <p>A contract created from an external reference does not carry its own Wasm hash. Instead the
   * reference names an owner contract and a tag, and the owner holds a <em>persistent</em> contract
   * data entry keyed by that tag whose value is the 32-byte hash of an existing Wasm. This performs
   * exactly that lookup; the owner contract is not invoked.
   *
   * <p>Example:
   *
   * <pre>{@code
   * ContractExecutable executable = instance.getExecutable();
   * if (executable.getDiscriminant() == ContractExecutableType.CONTRACT_EXECUTABLE_EXTERNAL_REF) {
   *   byte[] wasmHash = server.getExternalRefWasmHash(executable.getExternal_ref());
   *   byte[] wasm = server.getContractWasmByHash(wasmHash);
   * }
   * }</pre>
   *
   * @param externalRef The external executable reference, for example the {@code external_ref} arm
   *     of a contract instance's executable.
   * @return The 32-byte Wasm hash the reference resolves to.
   * @throws IllegalArgumentException If {@code externalRef} is null or structurally incomplete, or
   *     its owner is not a contract and so cannot hold the tag entry that names the Wasm.
   * @throws ExternalRefNotFoundException If the tag entry does not exist or has been archived.
   * @throws ContractWasmRetrievalException If the tag entry does not hold a 32-byte Wasm hash, or
   *     the RPC response contains unexpected ledger entry data.
   * @throws org.stellar.sdk.exception.NetworkException The following three exceptions are
   *     subclasses of NetworkException, thrown on RPC or transport failures.
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  public byte[] getExternalRefWasmHash(ContractExecutableExternalRef externalRef) {
    if (externalRef == null) {
      throw new IllegalArgumentException("externalRef must not be null");
    }

    SCAddress ownerAddress = externalRef.getExecutable_owner();
    if (ownerAddress == null) {
      throw new IllegalArgumentException("externalRef is missing its owner");
    }
    if (ownerAddress.getDiscriminant() == null) {
      throw new IllegalArgumentException("externalRef owner is missing its address type");
    }
    if (ownerAddress.getDiscriminant() != SCAddressType.SC_ADDRESS_TYPE_CONTRACT) {
      // Only a contract can hold the persistent tag entry that names the Wasm, so any other owner
      // is unresolvable; fail before spending a request on it.
      throw new IllegalArgumentException(
          "External executable owner "
              + describeExternalRefOwner(ownerAddress)
              + " is not a contract, so it cannot hold the tag entry that names the Wasm");
    }
    if (ownerAddress.getContractId() == null) {
      throw new IllegalArgumentException("externalRef owner is missing its contract ID");
    }
    if (externalRef.getTag() == null
        || externalRef.getTag().getSCString() == null
        || externalRef.getTag().getSCString().getBytes() == null) {
      throw new IllegalArgumentException("externalRef is missing its tag");
    }
    String owner = Address.fromSCAddress(ownerAddress).toString();
    byte[] tag = externalRef.getTag().getSCString().getBytes();

    // The tag is an unbounded SCString and may be binary, so it is reused as-is rather than
    // decoded; a lenient decode would build the key of a different entry.
    Optional<GetLedgerEntriesResponse.LedgerEntryResult> entry =
        getContractData(owner, Scv.toExecutableTag(tag), Durability.PERSISTENT);
    if (!entry.isPresent()) {
      throw new ExternalRefNotFoundException(owner, tag);
    }

    LedgerEntry.LedgerEntryData ledgerEntryData =
        parseLedgerEntryData(
            entry.get().getXdr(),
            "Failed to parse external executable tag ledger entry, owner: " + owner);
    if (ledgerEntryData.getDiscriminant() != LedgerEntryType.CONTRACT_DATA
        || ledgerEntryData.getContractData() == null) {
      throw new ContractWasmRetrievalException(
          "Unexpected ledger entry type for external executable tag entry, owner: " + owner);
    }

    SCVal value = ledgerEntryData.getContractData().getVal();
    if (value == null
        || value.getDiscriminant() != SCValType.SCV_BYTES
        || value.getBytes() == null
        || value.getBytes().getSCBytes() == null
        || value.getBytes().getSCBytes().length != 32) {
      throw new ContractWasmRetrievalException(
          "External executable tag entry on " + owner + " does not hold a 32-byte Wasm hash");
    }
    return value.getBytes().getSCBytes();
  }

  /**
   * Fetches the Wasm bytecode of a deployed contract by its contract ID.
   *
   * <p>This first reads the contract instance ledger entry to discover the executable, then fetches
   * the {@code CONTRACT_CODE} ledger entry referenced by the instance.
   *
   * <p>A contract created from a <a href="https://stellar.org/protocol/cap-85"
   * target="_blank">CAP-85</a> external executable reference carries no Wasm hash of its own, so
   * its reference is resolved to one first (see {@link #getExternalRefWasmHash(
   * ContractExecutableExternalRef)}) at the cost of one extra request.
   *
   * @param contractId The contract ID. Encoded as a Stellar Contract Address.
   * @return The contract Wasm bytecode.
   * @throws IllegalArgumentException If the contract ID is not a valid contract strkey.
   * @throws ContractInstanceNotFoundException If the contract instance ledger entry does not exist.
   * @throws StellarAssetContractHasNoWasmException If the contract is a Stellar Asset Contract,
   *     which has no Wasm.
   * @throws ExternalRefNotFoundException If the contract follows an external executable reference
   *     whose tag entry does not exist or has been archived.
   * @throws ContractCodeNotFoundException If the contract code ledger entry does not exist or has
   *     been archived.
   * @throws ContractWasmRetrievalException If the RPC response contains unexpected ledger entry
   *     data, including an external executable reference the instance holds that cannot be
   *     resolved, such as one whose owner is not a contract.
   * @throws org.stellar.sdk.exception.NetworkException The following three exceptions are
   *     subclasses of NetworkException, thrown on RPC or transport failures.
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  public byte[] getContractWasm(String contractId) {
    if (!StrKey.isValidContract(contractId)) {
      throw new IllegalArgumentException("Invalid contract ID, expected a C... address");
    }

    Address address = new Address(contractId);
    LedgerKey ledgerKey =
        LedgerKey.builder()
            .discriminant(LedgerEntryType.CONTRACT_DATA)
            .contractData(
                LedgerKey.LedgerKeyContractData.builder()
                    .contract(address.toSCAddress())
                    .key(Scv.toLedgerKeyContractInstance())
                    .durability(ContractDataDurability.PERSISTENT)
                    .build())
            .build();

    GetLedgerEntriesResponse response = this.getLedgerEntries(Collections.singleton(ledgerKey));
    List<GetLedgerEntriesResponse.LedgerEntryResult> entries = response.getEntries();
    if (entries == null || entries.isEmpty()) {
      throw new ContractInstanceNotFoundException(contractId);
    }

    LedgerEntry.LedgerEntryData ledgerEntryData =
        parseLedgerEntryData(
            entries.get(0).getXdr(),
            "Failed to parse contract instance ledger entry, contractId: " + contractId);
    if (ledgerEntryData.getDiscriminant() != LedgerEntryType.CONTRACT_DATA
        || ledgerEntryData.getContractData() == null) {
      throw new ContractWasmRetrievalException(
          "Unexpected ledger entry type for contract instance, contractId: " + contractId);
    }

    SCVal value = ledgerEntryData.getContractData().getVal();
    if (value == null
        || value.getDiscriminant() != SCValType.SCV_CONTRACT_INSTANCE
        || value.getInstance() == null) {
      throw new ContractWasmRetrievalException(
          "Unexpected ledger entry value for contract instance, contractId: " + contractId);
    }

    SCContractInstance instance = value.getInstance();
    ContractExecutable executable = instance.getExecutable();
    if (executable == null || executable.getDiscriminant() == null) {
      throw new ContractWasmRetrievalException(
          "Contract instance is missing an executable, contractId: " + contractId);
    }

    ContractExecutableType type = executable.getDiscriminant();
    if (type == ContractExecutableType.CONTRACT_EXECUTABLE_STELLAR_ASSET) {
      throw new StellarAssetContractHasNoWasmException(contractId);
    }
    if (type == ContractExecutableType.CONTRACT_EXECUTABLE_EXTERNAL_REF) {
      // A CAP-85 reference names its code indirectly; resolve the tag entry on the owner contract
      // to get the hash it currently points at, then proceed as for CONTRACT_EXECUTABLE_WASM.
      ContractExecutableExternalRef externalRef = executable.getExternal_ref();
      if (externalRef == null) {
        throw new ContractWasmRetrievalException(
            "Contract instance is missing its external executable reference, contractId: "
                + contractId);
      }
      byte[] wasmHash;
      try {
        wasmHash = getExternalRefWasmHash(externalRef);
      } catch (IllegalArgumentException e) {
        // The reference came off the ledger rather than from the caller, so an unusable one is
        // unexpected response data and belongs in the introspection exception hierarchy.
        throw new ContractWasmRetrievalException(
            "Contract instance holds an unusable external executable reference, contractId: "
                + contractId,
            e);
      }
      return getContractWasmByHash(wasmHash);
    }
    if (type != ContractExecutableType.CONTRACT_EXECUTABLE_WASM) {
      throw new ContractWasmRetrievalException(
          "Unsupported contract executable type: " + type + ", contractId: " + contractId);
    }

    Hash wasmHash = executable.getWasm_hash();
    if (wasmHash == null || wasmHash.getHash() == null) {
      throw new ContractWasmRetrievalException(
          "Contract instance is missing a Wasm hash, contractId: " + contractId);
    }
    return getContractWasmByHash(wasmHash.getHash());
  }

  /**
   * Fetches the Wasm bytecode of a deployed contract by its Wasm hash.
   *
   * @param wasmHash The 32-byte Wasm hash.
   * @return The contract Wasm bytecode.
   * @throws IllegalArgumentException If {@code wasmHash} is null or not 32 bytes.
   * @throws ContractCodeNotFoundException If the contract code ledger entry does not exist or has
   *     been archived.
   * @throws ContractWasmRetrievalException If the RPC response contains unexpected ledger entry
   *     data.
   * @throws org.stellar.sdk.exception.NetworkException The following three exceptions are
   *     subclasses of NetworkException, thrown on RPC or transport failures.
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  public byte[] getContractWasmByHash(byte[] wasmHash) {
    if (wasmHash == null) {
      throw new IllegalArgumentException("wasmHash must not be null");
    }
    if (wasmHash.length != 32) {
      throw new IllegalArgumentException(
          "wasmHash must be 32 bytes, got " + wasmHash.length + " bytes");
    }

    LedgerKey ledgerKey =
        LedgerKey.builder()
            .discriminant(LedgerEntryType.CONTRACT_CODE)
            .contractCode(
                LedgerKey.LedgerKeyContractCode.builder()
                    .hash(new Hash(Arrays.copyOf(wasmHash, wasmHash.length)))
                    .build())
            .build();

    GetLedgerEntriesResponse response = this.getLedgerEntries(Collections.singleton(ledgerKey));
    List<GetLedgerEntriesResponse.LedgerEntryResult> entries = response.getEntries();
    if (entries == null || entries.isEmpty()) {
      throw new ContractCodeNotFoundException(Arrays.copyOf(wasmHash, wasmHash.length));
    }

    LedgerEntry.LedgerEntryData ledgerEntryData =
        parseLedgerEntryData(entries.get(0).getXdr(), "Failed to parse contract code ledger entry");
    if (ledgerEntryData.getDiscriminant() != LedgerEntryType.CONTRACT_CODE
        || ledgerEntryData.getContractCode() == null) {
      throw new ContractWasmRetrievalException("Unexpected ledger entry type for contract code");
    }

    ContractCodeEntry codeEntry = ledgerEntryData.getContractCode();
    byte[] code = codeEntry.getCode();
    if (code == null) {
      throw new ContractWasmRetrievalException("Contract code ledger entry has no code bytes");
    }
    return code;
  }

  /**
   * Fetches and parses the SEP-0046 metadata of a deployed contract.
   *
   * <p>This method fetches the contract Wasm and parses it locally. When you need more than one
   * introspection view from the same contract, prefer {@link #getContractInfo(String)} to avoid
   * fetching the Wasm multiple times.
   *
   * @param contractId The contract ID, encoded as a Stellar Contract Address.
   * @return The parsed {@link ContractMeta}.
   * @see #getContractWasm(String)
   */
  public ContractMeta getContractMeta(String contractId) {
    return ContractMeta.fromWasm(getContractWasm(contractId));
  }

  /**
   * Fetches and parses the SEP-0048 interface specification of a deployed contract.
   *
   * <p>This method fetches the contract Wasm and parses it locally. When you need more than one
   * introspection view from the same contract, prefer {@link #getContractInfo(String)} to avoid
   * fetching the Wasm multiple times.
   *
   * @param contractId The contract ID, encoded as a Stellar Contract Address.
   * @return The parsed {@link ContractSpec}.
   * @see #getContractWasm(String)
   */
  public ContractSpec getContractSpec(String contractId) {
    return ContractSpec.fromWasm(getContractWasm(contractId));
  }

  /**
   * Fetches and parses the SEP-0046 metadata, SEP-0048 specification, and environment metadata of a
   * deployed contract.
   *
   * <p>This method issues two RPC requests (one for the contract instance ledger entry, one for the
   * contract code ledger entry) and parses the Wasm a single time. Prefer this over calling {@link
   * #getContractMeta} and {@link #getContractSpec} separately when more than one view is needed.
   *
   * @param contractId The contract ID, encoded as a Stellar Contract Address.
   * @return The parsed {@link ContractInfo}.
   * @see #getContractWasm(String)
   */
  public ContractInfo getContractInfo(String contractId) {
    return ContractInfo.fromWasm(getContractWasm(contractId));
  }

  /**
   * Renders an external executable owner for an error message, without assuming the address is
   * well-formed -- the reference may have been built by hand.
   */
  private static String describeExternalRefOwner(SCAddress ownerAddress) {
    if (ownerAddress == null || ownerAddress.getDiscriminant() == null) {
      return "(missing)";
    }
    try {
      return Address.fromSCAddress(ownerAddress).toString();
    } catch (RuntimeException e) {
      return "(" + ownerAddress.getDiscriminant() + ")";
    }
  }

  private static LedgerEntry.LedgerEntryData parseLedgerEntryData(String xdr, String errorContext) {
    if (xdr == null || xdr.isEmpty()) {
      throw new ContractWasmRetrievalException(errorContext + ": empty XDR payload");
    }
    try {
      return LedgerEntry.LedgerEntryData.fromXdrBase64(xdr);
    } catch (IOException | IllegalArgumentException e) {
      throw new ContractWasmRetrievalException(errorContext, e);
    }
  }

  public static Transaction assembleTransaction(
      Transaction transaction, SimulateTransactionResponse simulateTransactionResponse) {
    if (!transaction.isSorobanTransaction()) {
      throw new IllegalArgumentException(
          "unsupported transaction: must contain exactly one InvokeHostFunctionOperation, BumpSequenceOperation, or RestoreFootprintOperation");
    }

    long classicFeeNum = transaction.getFee();
    if (transaction.getSorobanData() != null) {
      classicFeeNum -= transaction.getSorobanData().getResourceFee().getInt64();
    }

    long minResourceFeeNum =
        Optional.ofNullable(simulateTransactionResponse.getMinResourceFee()).orElse(0L);
    long fee = classicFeeNum + minResourceFeeNum;
    Operation operation = transaction.getOperations()[0];

    if (operation instanceof InvokeHostFunctionOperation) {
      // If the operation is an InvokeHostFunctionOperation, we need to update the auth entries if
      // existing entries are empty and the simulation result contains auth entries.
      if (simulateTransactionResponse.getResults() == null
          || simulateTransactionResponse.getResults().size() != 1) {

        throw new IllegalArgumentException(
            "invalid simulateTransactionResponse: results must contain exactly one element if the operation is an InvokeHostFunctionOperation");
      }

      SimulateTransactionResponse.SimulateHostFunctionResult simulateHostFunctionResult =
          simulateTransactionResponse.getResults().get(0);

      Collection<SorobanAuthorizationEntry> existingEntries =
          ((InvokeHostFunctionOperation) operation).getAuth();
      if (existingEntries.isEmpty()
          && simulateHostFunctionResult.getAuth() != null
          && !simulateHostFunctionResult.getAuth().isEmpty()) {
        List<SorobanAuthorizationEntry> authorizationEntries =
            new ArrayList<>(simulateHostFunctionResult.getAuth().size());
        for (String auth : simulateHostFunctionResult.getAuth()) {
          try {
            authorizationEntries.add(SorobanAuthorizationEntry.fromXdrBase64(auth));
          } catch (IOException e) {
            throw new IllegalArgumentException("Invalid auth: " + auth, e);
          }
        }

        operation =
            InvokeHostFunctionOperation.builder()
                .hostFunction(((InvokeHostFunctionOperation) operation).getHostFunction())
                .sourceAccount(operation.getSourceAccount())
                .auth(authorizationEntries)
                .build();
      }
    }

    SorobanTransactionData sorobanData;
    try {
      sorobanData =
          SorobanTransactionData.fromXdrBase64(simulateTransactionResponse.getTransactionData());
    } catch (IOException e) {
      throw new IllegalArgumentException(
          "Invalid transactionData: " + simulateTransactionResponse.getTransactionData(), e);
    }

    return new Transaction(
        transaction.getSourceAccount(),
        fee,
        transaction.getSequenceNumber(),
        new Operation[] {operation},
        transaction.getMemo(),
        transaction.getPreconditions(),
        sorobanData,
        transaction.getNetwork());
  }

  /**
   * Sends a request to the Stellar RPC instance.
   *
   * @param method The method to call.
   * @param params The parameters to send.
   * @param responseType The response type to expect.
   * @param <T> The type of the request parameters.
   * @param <R> The type of the response result.
   * @return The response from the Stellar RPC instance.
   * @throws org.stellar.sdk.exception.NetworkException All the exceptions below are subclasses of
   *     NetworkException
   * @throws SorobanRpcException If the Stellar RPC instance returns an error response.
   * @throws RequestTimeoutException If the request timed out.
   * @throws ConnectionErrorException When the request cannot be executed due to cancellation or
   *     connectivity problems, etc.
   */
  private <T, R> R sendRequest(
      String method, @Nullable T params, TypeToken<SorobanRpcResponse<R>> responseType) {
    String requestId = generateRequestId();
    ResponseHandler<SorobanRpcResponse<R>> responseHandler = new ResponseHandler<>(responseType);
    SorobanRpcRequest<T> sorobanRpcRequest = new SorobanRpcRequest<>(requestId, method, params);
    RequestBody requestBody =
        RequestBody.create(
            gson.toJson(sorobanRpcRequest).getBytes(StandardCharsets.UTF_8), JSON_MEDIA_TYPE);

    Request request = new Request.Builder().url(this.serverURI).post(requestBody).build();
    try (Response response = this.httpClient.newCall(request).execute()) {
      SorobanRpcResponse<R> sorobanRpcResponse = responseHandler.handleResponse(response);
      if (sorobanRpcResponse.getError() != null) {
        SorobanRpcResponse.Error error = sorobanRpcResponse.getError();
        throw new SorobanRpcException(error.getCode(), error.getMessage(), error.getData());
      }
      return sorobanRpcResponse.getResult();
    } catch (SocketTimeoutException e) {
      throw new RequestTimeoutException(e);
    } catch (IOException e) {
      throw new ConnectionErrorException(e);
    }
  }

  private static boolean containsMuxedAddress(SCVal val) {
    switch (val.getDiscriminant()) {
      case SCV_ADDRESS:
        SCAddressType type = val.getAddress().getDiscriminant();
        return type == SCAddressType.SC_ADDRESS_TYPE_MUXED_ACCOUNT
            || type == SCAddressType.SC_ADDRESS_TYPE_MUXED_CONTRACT;
      case SCV_VEC:
        if (val.getVec() != null) {
          for (SCVal element : val.getVec().getSCVec()) {
            if (containsMuxedAddress(element)) return true;
          }
        }
        return false;
      case SCV_MAP:
        if (val.getMap() != null) {
          for (SCMapEntry entry : val.getMap().getSCMap()) {
            if (containsMuxedAddress(entry.getKey()) || containsMuxedAddress(entry.getVal())) {
              return true;
            }
          }
        }
        return false;
      default:
        return false;
    }
  }

  @Override
  public void close() throws IOException {
    this.httpClient.connectionPool().evictAll();
  }

  private static String generateRequestId() {
    return UUID.randomUUID().toString();
  }

  /**
   * Represents the "durability keyspace" that this ledger key belongs to, check {@link
   * SorobanServer#getContractData} for more details.
   */
  public enum Durability {
    TEMPORARY,
    PERSISTENT
  }

  /** Strategy for sleeping between retries in a retry loop. */
  @FunctionalInterface
  public interface SleepStrategy extends IntFunction<Long> {
    // apply as in apply(iterationNumber) -> millisecondsToSleep
    Long apply(int iteration);
  }
}
