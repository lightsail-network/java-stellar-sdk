# Changelog

## Pending

### Update
- fix: `AssembledTransaction.simulate()` drops the transaction built and submitted before it. `submit()` after a new simulation sends the new transaction instead of polling the previous one, and after a failed simulation `sign()` and `submit()` throw `NotYetSimulatedException` and `result()` throws `SimulationFailedException` instead of `NullPointerException`.
- fix: the builders of `ManageSellOfferOperation` and `ManageBuyOfferOperation` throw `IllegalArgumentException` for a negative `offerId`, which the network rejects as malformed. ([#843](https://github.com/lightsail-network/java-stellar-sdk/issues/843))
- docs: `MemoText.getText()` says that it replaces bytes that are not valid UTF-8, and points to `getBytes()` for the unchanged memo. ([#843](https://github.com/lightsail-network/java-stellar-sdk/issues/843))
- fix: `Sep10Challenge.newChallenge` and `readChallengeTransaction` throw `InvalidSep10ChallengeException` for a client account ID, client signing key or server account ID that isn't a valid `G...` address. Some of these strings used to cause an `IllegalArgumentException` or an `ArrayIndexOutOfBoundsException` instead, because only their version byte was checked, not their length or checksum. `verifyChallengeTransactionSigners` and `verifyChallengeTransactionThreshold` now ignore a malformed `G...` signer, like any other signer that isn't an account ID. ([#836](https://github.com/lightsail-network/java-stellar-sdk/issues/836))
- fix: `StrKey.encode*` and `SignerKey` throw `IllegalArgumentException` for data that decoding would reject, such as a key that isn't 32 bytes long or an empty signed payload, instead of producing a strkey that can't be read back. ([#836](https://github.com/lightsail-network/java-stellar-sdk/issues/836))
- fix: `StrKey.decode*` and `StrKey.isValid*` reject strkeys that contain non-ASCII characters. Some of these characters were read as the ASCII character with the same low byte, and some made `decode*` throw `ArrayIndexOutOfBoundsException` instead of `IllegalArgumentException`. ([#857](https://github.com/lightsail-network/java-stellar-sdk/pull/857))
- fix: `Scv.fromMap` throws `IllegalArgumentException` when a key repeats, instead of silently keeping only the last of its entries. ([#838](https://github.com/lightsail-network/java-stellar-sdk/issues/838))
- fix: `Sep45Challenge.readChallengeAuthorizationEntries`, and so `verifyChallengeAuthorizationEntries`, throw `InvalidSep45ChallengeException` for a challenge that repeats an argument, instead of using its last value. ([#838](https://github.com/lightsail-network/java-stellar-sdk/issues/838))
- fix: operations throw `IllegalArgumentException` when they are created with an amount whose absolute value is greater than 2^256 - 1.
- fix: `PathPaymentStrictReceiveOperation` and the constructors of `LiquidityPoolDepositOperation` and `LiquidityPoolWithdrawOperation` handle amounts like the other operations. An amount with more than 7 decimal places is rejected when the operation is created, and the amounts get a scale of 7, so the operation equals the one decoded from its XDR.
- fix: `Price` requires a numerator and a denominator greater than 0, as the network does, and `Price.fromString` throws `IllegalArgumentException` for a price that a 32-bit fraction can't represent, instead of returning one such as `1/0` or `0/1`. Decoding an operation with an invalid price throws as well. ([#839](https://github.com/lightsail-network/java-stellar-sdk/issues/839))
- fix: `Price.toString` no longer uses scientific notation for prices below 0.000001. ([#839](https://github.com/lightsail-network/java-stellar-sdk/issues/839))
- fix: `Auth.authorizeEntry` throws `IllegalArgumentException` when `validUntilLedgerSeq` differs from the value that a signature on another credential node of the entry commits to, instead of silently invalidating that signature. A `forAddress` that matches no credential node is now rejected before the signer is called. ([#840](https://github.com/lightsail-network/java-stellar-sdk/issues/840))
- fix: `TransactionPreconditions.fromXdr` reads a `minSeqLedgerGap` of 2^31 or more correctly. It used to become negative, so the decoded transaction couldn't be hashed, signed or encoded again. ([#837](https://github.com/lightsail-network/java-stellar-sdk/issues/837))
- fix: `Predicate.AbsBefore` and `Predicate.RelBefore` throw `IllegalArgumentException` for a time greater than 2^63 - 1, instead of encoding it as a negative time, which the network rejects. ([#837](https://github.com/lightsail-network/java-stellar-sdk/issues/837))
- fix: `SetTrustlineFlagsOperation.fromXdr` throws `IllegalArgumentException` for unknown flags, instead of dropping them. Decoding a transaction with such an operation throws as well. ([#837](https://github.com/lightsail-network/java-stellar-sdk/issues/837))
- fix: `Account` and `AccountResponse` throw `ArithmeticException` when the sequence number would exceed `Long.MAX_VALUE`, instead of continuing with a negative one. `TransactionBuilder.build()` throws it for such a source account. ([#837](https://github.com/lightsail-network/java-stellar-sdk/issues/837))

## 6.1.0

**This release fixes two security issues in SEP-10 challenge verification. Servers that authenticate clients with `Sep10Challenge` should upgrade.**

### Update
- fix: `Sep10Challenge.verifyChallengeTransactionSigners`, and so `verifyChallengeTransactionThreshold`, reject a challenge signed only by the server and the `client_domain` key. It used to pass and return an empty set, so anyone who could set `client_domain` to a domain they control could authenticate as an account that doesn't exist, or as one whose threshold is 0, without any of its keys. ([#855](https://github.com/lightsail-network/java-stellar-sdk/pull/855))
- fix: `Sep10Challenge.verifyChallengeTransactionThreshold` ignores signers with zero weight, such as an old master key disabled after a key rotation, which Horizon still lists. Such a key no longer authenticates an account whose threshold is 0, and a challenge that also carries its signature is rejected as having unrecognized signatures, since SEP-10 requires every client signature to be from a signer of the account. ([#855](https://github.com/lightsail-network/java-stellar-sdk/pull/855))
- feat: `GetLedgerEntriesResponse.LedgerEntryResult` has `extXdr`, the entry's `LedgerEntryExt`, which names its sponsor, and `parseExtXdr()` to read it. `GetHealthResponse` has `latestLedgerCloseTime` and `oldestLedgerCloseTime`. ([#847](https://github.com/lightsail-network/java-stellar-sdk/pull/847))
- fix: XDR-JSON (`toJson()`/`fromJson()`) now matches SEP-51 and the output of rs-stellar-xdr, js-stellar-sdk, and py-stellar-xdr, checked against about 3,900 reference vectors. JSON in the old forms no longer reads back. ([#841](https://github.com/lightsail-network/java-stellar-sdk/pull/841))
  - Enum members and union arms are split into words: `txSUCCESS` is `tx_success` instead of `txsuccess`, `opINNER` is `op_inner`, `WasmInsnExec` is `wasm_insn_exec`, and `IPv4` is `i_pv4`.
  - `AssetCode` (`AllowTrustOp.asset`) is the bare code, such as `"FIL"`, instead of `{"credit_alphanum4":"FIL"}`. `MuxedAccount.MuxedAccountMed25519` is an `M...` strkey and `MuxedContract` a `W...` strkey, instead of objects.
  - Values that used to throw are now written: an `SCAddress` holding a muxed contract (`W...`), and an absent optional union arm, such as an `SCVal` vec or map or the `not` of a `ClaimPredicate`, which is `null` instead of a `NullPointerException`.
  - An ed25519 signed payload signer with an empty payload has no SEP-51 form, so `toJson()` throws `IllegalArgumentException` instead of writing a `P...` strkey that `fromJson` can't read back.
- fix: `fromXdrBase64` and `fromXdrByteArray` on the XDR classes throw `IOException` when bytes are left after the value, instead of ignoring them, so `AbstractTransaction.fromEnvelopeXdr` rejects an envelope with extra bytes, as the network does. ([#842](https://github.com/lightsail-network/java-stellar-sdk/pull/842))
- fix: `TransactionPreconditions.fromXdr` keeps a `PRECOND_V2` whose fields are all at their defaults, so the decoded transaction keeps its XDR bytes and hash instead of re-encoding as `PRECOND_TIME` or `PRECOND_NONE`. Such preconditions are no longer `equals` to ones built with the same field values, since they encode differently. ([#850](https://github.com/lightsail-network/java-stellar-sdk/pull/850))
- fix: `FeeBumpTransaction.createWithBaseFee` and `createWithFee` wrap a V0 inner transaction as its exact V1 equivalent, with the same fee, hash and signatures. A V0 transaction with more than one operation no longer gets a fee that invalidates its signatures, one without time bounds no longer throws `IllegalStateException`, and `createWithFee` no longer builds a fee bump whose `hash()`, `sign(KeyPair)` and `toEnvelopeXdrBase64()` throw `NullPointerException`. ([#846](https://github.com/lightsail-network/java-stellar-sdk/pull/846))
- fix: `Asset.compareTo` orders same-code assets by the issuers' raw Ed25519 key bytes instead of their strkey text, matching the order the network requires. ([#832](https://github.com/lightsail-network/java-stellar-sdk/pull/832))
- fix: `Sep45Challenge.readChallengeAuthorizationEntries`, and so `verifyChallengeAuthorizationEntries`, throw `InvalidSep45ChallengeException` instead of `IllegalArgumentException` or `NullPointerException` for malformed input: an unknown XDR enum value, a string that isn't base64, a map argument without its map, and an argument that should be a string but isn't. ([#848](https://github.com/lightsail-network/java-stellar-sdk/pull/848))

## 6.0.0

**This release adds support for Protocol 30.**

### Update
- feat: support CAP-84 muxed contract addresses (`W...`). Like a muxed account (`M...`), one is only valid as a destination, such as the `to` of a SAC `transfer`. ([#827](https://github.com/lightsail-network/java-stellar-sdk/pull/827))
  - New `StrKey.encodeMuxedContract`, `StrKey.decodeMuxedContract`, and `StrKey.isValidMuxedContract`. The raw form is the 32-byte contract ID followed by the 8-byte big-endian ID (SEP-23).
  - `Address` parses `W...` and converts it to and from `SCAddress` and `SCVal` (`Address.AddressType.MUXED_CONTRACT`, `Address.fromMuxedContract(byte[])`), so return values and events holding one now decode. `Scv.toMap` sorts them as keys.
- feat: add `contractMuxed` and `contractMuxedId` to `ContractCreditedEffectResponse`, set when a SAC `transfer` or `mint` goes to a `W...` address. ([#828](https://github.com/lightsail-network/java-stellar-sdk/pull/828))
- feat: check addresses the Soroban network would reject before building anything: `Auth` signs only for `G...`/`C...` addresses, `SorobanServer.getContractData` takes a `C...` and no muxed address in the key, and `TransactionBuilder.buildRestoreAssetBalanceEntryTransaction` takes a `C...` `balanceOwner`. These now throw `IllegalArgumentException` instead of failing at simulation or submission. ([#827](https://github.com/lightsail-network/java-stellar-sdk/pull/827))
- fix: `AssembledTransaction` waits between `getTransaction` polls (1s, then 1.5× longer each time up to 6s, until `submitTimeout`) instead of polling continuously, and a network error while polling now propagates as `NetworkException` instead of being retried. This covers `submit`, `signAndSubmit`, `restoreFootprint`, and `ContractClient.invoke`. ([#819](https://github.com/lightsail-network/java-stellar-sdk/pull/819))
- fix: always encode text as UTF-8 instead of the JVM default charset in `Scv.toString(String)`, `Sep10Challenge`, `Util.paddedByteArray(String, int)`, and `SorobanServer` requests. ([#820](https://github.com/lightsail-network/java-stellar-sdk/pull/820))
- fix: `StrKey.decodeClaimableBalance` and `StrKey.isValidClaimableBalance` reject a claimable balance ID whose type byte is not 0, as SEP-23 requires, so `new Address(...)` now fails up front for one. ([#826](https://github.com/lightsail-network/java-stellar-sdk/pull/826))
- refactor: deprecate `GetEventsResponse.EventInfo.inSuccessfulContractCall`. Stellar RPC no longer returns it ([stellar-rpc#1050](https://github.com/stellar/stellar-rpc/pull/1050)), so it is `null`; it will be removed in 7.0.0. ([#825](https://github.com/lightsail-network/java-stellar-sdk/pull/825))
- chore: upgrade generated XDR definitions to Protocol 30 (CAP-84, CAP-87, CAP-88). ([#822](https://github.com/lightsail-network/java-stellar-sdk/pull/822))
- chore: update dependencies and build tooling (OkHttp `4.12.1`, Gson `2.15.0`, Bouncy Castle `1.86`, Commons Codec `1.23.0`, Gradle `9.8.2`, Kotlin `2.4.21`, Spotless plugin `8.10.4`, Lombok plugin `9.8.2`, NMCP plugin `1.6.2`). Bouncy Castle `1.86` fixes [CVE-2026-8763](https://github.com/advisories/GHSA-9pwp-9qqc-pr26) (critical) and [CVE-2026-13506](https://github.com/advisories/GHSA-qp49-qgx5-5m26) (high) in the `1.84` shipped with 5.0.0. ([#824](https://github.com/lightsail-network/java-stellar-sdk/pull/824))

## 5.0.0

### Breaking changes
- feat!: CAP-71 `SOROBAN_CREDENTIALS_ADDRESS_V2` credentials are now the default on both ends of the authorization flow — the entries this SDK builds, and the entries it asks RPC to record during simulation. ([#815](https://github.com/lightsail-network/java-stellar-sdk/pull/815))
  - `Auth.authorizeInvocation` builds `ADDRESS_V2` entries. The `credentialsType` overloads are the legacy opt-out: pass `SOROBAN_CREDENTIALS_ADDRESS` for the pre-CAP-71 format.
  - `SorobanServer.simulateTransaction` sends `useUpgradedAuth: true`, so simulation records `ADDRESS_V2` entries. Pass `false` to the four-argument overload for the legacy format. The same default flows through `SorobanServer.prepareTransaction`, `ContractClient.invoke`, and `AssembledTransaction.simulate`, each of which has its own `useUpgradedAuth` opt-out.
  - `Sep45Challenge.buildChallengeAuthorizationEntries` follows the new default too, so on a protocol 27 network the challenge it hands to the client carries `ADDRESS_V2` entries. This flip is felt by the client signing the challenge rather than by the anchor calling the SDK, and SEP-45 does not specify a credential format, so it has its own `useUpgradedAuth` opt-out for anchors serving clients whose SDK predates CAP-71. Challenge parsing and verification accept both credential arms either way.
  - There is no need to migrate the moment protocol 27 activates. `ADDRESS_V2` entries are only valid on networks that have activated CAP-71 (protocol 27), and the legacy `SOROBAN_CREDENTIALS_ADDRESS` type stays valid until protocol 28 — use the opt-outs until the signing clients are ready.
  - `useUpgradedAuth` is transitional: once RPC records `ADDRESS_V2` credentials by default (protocol 28) it becomes a no-op, so do not rely on passing `false` to keep receiving the legacy format.
  - Code that reads the credential arm by hand must handle `getAddressV2()` and not just `getAddress()`, or use `Auth.getAddressCredentials`, which extracts the inner `SorobanAddressCredentials` from any address-based arm.
  - A hand-rolled signer that hardcodes the legacy `ENVELOPE_TYPE_SOROBAN_AUTHORIZATION` preimage now produces signatures the network rejects — build the payload with `Auth.buildAuthorizationEntryPreimage`, which picks the address-bound preimage off the entry. SDK-driven signing (`Auth.authorizeEntry`, `AssembledTransaction.signAuthEntries`, `ContractClient`) needs no change.

### Update
- feat: add CAP-85 external executable reference support. A contract instance can now hold a `CONTRACT_EXECUTABLE_EXTERNAL_REF` executable — an owner contract plus an owner-scoped tag — instead of its own Wasm hash. The owner publishes the Wasm hash in a persistent contract data entry keyed by `SCV_EXECUTABLE_TAG(tag)`, so it can upgrade every contract referencing that tag at once. ([#817](https://github.com/lightsail-network/java-stellar-sdk/pull/817))
  - New `SorobanServer.getExternalRefWasmHash(ContractExecutableExternalRef)` resolves a reference to the 32-byte Wasm hash it names, with a single `getLedgerEntries` call; the owner contract is not invoked.
  - `SorobanServer.getContractWasm` — and so `getContractMeta`, `getContractSpec`, and `getContractInfo` — follows an external reference automatically, at the cost of that one extra request.
  - New `ExternalRefNotFoundException` (a `ContractIntrospectionException`) is thrown when the tag entry is missing or archived. An unresolvable reference — one whose owner is not a contract, say, since only a contract can hold the tag entry — is rejected before any request is made: `getExternalRefWasmHash` throws `IllegalArgumentException`, where the reference is the caller's own argument, while `getContractWasm` reports it as `ContractWasmRetrievalException`, where it came off the ledger instead. Every `getContractWasm` failure therefore stays catchable as `ContractIntrospectionException`.
  - New `InvokeHostFunctionOperation.createContractFromExternalRefOperationBuilder(...)` builds a `CREATE_CONTRACT_V2` operation that deploys from a reference instead of a Wasm hash, taking the owner contract plus a `String` or `byte[]` tag.
  - New `Scv.toExecutableTag(String)` / `Scv.toExecutableTag(byte[])` / `Scv.fromExecutableTag(SCVal)` for the `SCV_EXECUTABLE_TAG` value. A tag is an unbounded `SCString` that need not be valid UTF-8 and identifies the code being deployed, so it is never decoded leniently: `fromExecutableTag` returns raw bytes, ledger keys are built from the original bytes, and binary tags are passed through undecoded.
  - New `Util.decodeUtf8(byte[])` returns `Optional<String>` — the text when the bytes are valid UTF-8, empty otherwise. Use it to display a tag, falling back to the raw bytes, instead of a lenient decode that would render two distinct tags identically.
  - `ScvComparator` orders the new `SCV_EXECUTABLE_TAG` value (lexicographic unsigned bytes) and the new executable arm (by owner, then tag), so a contract instance holding an external reference sorts correctly.
  - CAP-85 requires protocol 28. On an earlier network the new executable arm is not accepted, so deploying from a reference fails at submission; the read paths never encounter one, since no contract can hold a reference there.
- feat: add `useUpgradedAuth` opt-outs at every layer that simulates: `SorobanServer.prepareTransaction(Transaction, boolean)`, `AssembledTransaction.simulate(boolean, boolean)`, and the `ContractClient.invoke` overload taking `useUpgradedAuth`. Derived transactions inherit the choice — the restore transaction `AssembledTransaction` builds during automatic restoration simulates with the same flag rather than falling back to the default. ([#815](https://github.com/lightsail-network/java-stellar-sdk/pull/815))
- feat: add a `useUpgradedAuth` opt-out to `Sep45Challenge.buildChallengeAuthorizationEntries`. SEP-45 does not specify a credential format, and the challenge entries are signed by a remote client rather than by the caller, so an anchor serving clients whose SDK cannot sign the address-bound payload can pass `false` to keep issuing legacy challenges. ([#815](https://github.com/lightsail-network/java-stellar-sdk/pull/815))
- chore: upgrade generated XDR definitions to Protocol 28. ([#816](https://github.com/lightsail-network/java-stellar-sdk/pull/816))

## 4.0.1

### Update
- fix: allow `extendTo` to be 0 in `ExtendFootprintTTLOperation`. ([#810](https://github.com/lightsail-network/java-stellar-sdk/issues/810))

## 4.0.0

This release contains everything from 4.0.0-beta0, plus the changes made since. Below is the changelog since 3.1.0.

### Breaking changes
- refactor: redesign `Auth.Signer` to natively support custom account contracts (BLS, WebAuthn / secp256r1, threshold, policy contracts, ...). ([#806](https://github.com/lightsail-network/java-stellar-sdk/pull/806))
  - `Auth.Signer.sign` now returns the signature `SCVal` accepted by the account contract at the credential node being signed — the default Stellar Account shape for a `G...` account, or whatever a custom account contract's `__check_auth` expects — instead of an `Auth.Signature`. The returned value is attached verbatim. This also unlocks signing a custom-contract delegate node of a `SOROBAN_CREDENTIALS_ADDRESS_WITH_DELEGATES` entry (CAP-71-01).
  - `Auth.Signature` has been removed.
  - Client-side ed25519 signature verification inside `authorizeEntry` is removed; the network performs the authoritative check via the account contract's `__check_auth` (a `null` return from a `Signer` is still rejected).
  - `Auth.authorizeInvocation(Signer, ...)`: the `publicKey` parameter is renamed to `address` (it already accepted `C...` contract addresses).
  - New `Auth.authorizationPayloadHash(HashIDPreimage)` returns the 32-byte payload an account contract receives in `__check_auth`.
  - New `Auth.defaultAccountSignatureScVal` builds the default Stellar Account signature shape (`Vec<Map{public_key, signature}>`), the building block for ed25519 `Signer`s that sign via an HSM or remote service. Two overloads accept either the raw `byte[]` ed25519 public key or a `G...` `accountId`. The `KeyPair` overloads are unchanged and produce byte-identical output.

  Migration for a custom (non-`KeyPair`) `Signer` targeting a classic `G...` account:

  ```java
  // before
  Auth.Signer signer =
      preimage -> {
        byte[] payload = Util.hash(preimage.toXdrByteArray());
        return new Auth.Signature(accountId, signRemotely(payload));
      };

  // after
  Auth.Signer signer =
      preimage ->
          Auth.defaultAccountSignatureScVal(
              accountId, signRemotely(Auth.authorizationPayloadHash(preimage)));
  ```

### Update
- feat: add CAP-0071 (Protocol 27) Soroban authorization support. ([#804](https://github.com/lightsail-network/java-stellar-sdk/pull/804))
  - New credential types (from the Protocol 27 XDR):
    - `SOROBAN_CREDENTIALS_ADDRESS_V2` (CAP-71-02) — same fields as the legacy `ADDRESS`, but the signed payload is bound to the signer's address.
    - `SOROBAN_CREDENTIALS_ADDRESS_WITH_DELEGATES` (CAP-71-01) — delegated / multi-party signing via a (possibly nested) tree of delegate signatures.
  - `Auth.authorizeEntry`:
    - Signs all three address-based credential types, selecting the signature payload from the credential type: legacy `ADDRESS` keeps the non-address-bound preimage; `ADDRESS_V2` and `ADDRESS_WITH_DELEGATES` sign the new address-bound `ENVELOPE_TYPE_SOROBAN_AUTHORIZATION_WITH_ADDRESS` preimage.
    - Gains an optional `forAddress` parameter that writes the signature into a specific (possibly nested) delegate node. All signers of one delegated entry sign the same payload, bound to the top-level address.
  - `Auth.authorizeInvocation`:
    - Still builds legacy `ADDRESS` entries by default, so its output stays valid on every network regardless of protocol 27 activation.
    - New `credentialsType` overloads opt in to `ADDRESS_V2`. The default will flip to V2 once Protocol 28 makes it mandatory.
  - New helpers in `Auth`:
    - `buildAuthorizationEntryPreimage` — builds the exact payload a signer must sign for a given entry.
    - `buildWithDelegatesEntry` / `Auth.DelegateSignature` — wrap an `ADDRESS`/`ADDRESS_V2` entry together with delegate signers, sorting each delegates level by address and rejecting duplicates, as the protocol requires.
    - `getAddressCredentials` — extracts the inner `SorobanAddressCredentials` from any address-based credential type.
  - `AssembledTransaction`: `signAuthEntries` and `needsNonInvokerSigningBy` handle all address-based credential types.
  - SEP-45 (`Sep45Challenge`):
    - Challenge parsing and building accept `ADDRESS_V2` entries in addition to the legacy type; delegated entries are rejected.
    - Challenge building fails fast on unsupported credential types instead of passing the entries through unsigned.
- feat: add `useUpgradedAuth` to `SorobanServer.simulateTransaction`, mapping to the `useUpgradedAuth` flag from [Stellar RPC v27.1.0](https://github.com/stellar/stellar-rpc/releases/tag/v27.1.0) to opt simulation into recording `ADDRESS_V2` (CAP-71) auth credentials. Best-effort and transitional; older RPC servers ignore it. ([#807](https://github.com/lightsail-network/java-stellar-sdk/pull/807))
- chore: upgrade generated XDR definitions to Protocol 27. ([#800](https://github.com/lightsail-network/java-stellar-sdk/pull/800))
- chore: update dependencies and build tooling to the latest compatible versions (Gradle `9.6.1`, Kotlin `2.4.0`, Spotless plugin `8.7.0`, Lombok plugin `9.5.0`, NMCP plugin `1.6.0`, Gson `2.14.0`, Commons Codec `1.22.0`). ([#808](https://github.com/lightsail-network/java-stellar-sdk/pull/808))

## 4.0.0-beta0

### Update
- chore: upgrade generated XDR definitions to Protocol 27. ([#800](https://github.com/lightsail-network/java-stellar-sdk/pull/800))
- feat: add CAP-0071 (Protocol 27) Soroban authorization support. ([#804](https://github.com/lightsail-network/java-stellar-sdk/pull/804))
  - New credential types (from the Protocol 27 XDR):
    - `SOROBAN_CREDENTIALS_ADDRESS_V2` (CAP-71-02) — same fields as the legacy `ADDRESS`, but the signed payload is bound to the signer's address.
    - `SOROBAN_CREDENTIALS_ADDRESS_WITH_DELEGATES` (CAP-71-01) — delegated / multi-party signing via a (possibly nested) tree of delegate signatures.
  - `Auth.authorizeEntry`:
    - Signs all three address-based credential types, selecting the signature payload from the credential type: legacy `ADDRESS` keeps the non-address-bound preimage; `ADDRESS_V2` and `ADDRESS_WITH_DELEGATES` sign the new address-bound `ENVELOPE_TYPE_SOROBAN_AUTHORIZATION_WITH_ADDRESS` preimage.
    - Gains an optional `forAddress` parameter that writes the signature into a specific (possibly nested) delegate node. All signers of one delegated entry sign the same payload, bound to the top-level address.
  - `Auth.authorizeInvocation`:
    - Still builds legacy `ADDRESS` entries by default, so its output stays valid on every network regardless of protocol 27 activation.
    - New `credentialsType` overloads opt in to `ADDRESS_V2`. The default will flip to V2 once Protocol 28 makes it mandatory.
  - New helpers in `Auth`:
    - `buildAuthorizationEntryPreimage` — builds the exact payload a signer must sign for a given entry.
    - `buildWithDelegatesEntry` / `Auth.DelegateSignature` — wrap an `ADDRESS`/`ADDRESS_V2` entry together with delegate signers, sorting each delegates level by address and rejecting duplicates, as the protocol requires.
    - `getAddressCredentials` — extracts the inner `SorobanAddressCredentials` from any address-based credential type.
  - `AssembledTransaction`: `signAuthEntries` and `needsNonInvokerSigningBy` handle all address-based credential types.
  - SEP-45 (`Sep45Challenge`):
    - Challenge parsing and building accept `ADDRESS_V2` entries in addition to the legacy type; delegated entries are rejected.
    - Challenge building fails fast on unsupported credential types instead of passing the entries through unsigned.

## 3.1.0

### Update
- fix: make `RootRequestBuilder` request the Horizon root endpoint as `/` instead of the percent-encoded `/%2F` path. ([#801](https://github.com/lightsail-network/java-stellar-sdk/pull/801))
- fix: make Horizon request builder URL generation idempotent so repeated `buildUri()` or `execute()` calls on the same builder do not duplicate path segments. ([#798](https://github.com/lightsail-network/java-stellar-sdk/pull/798))
- docs: add an [Agent Skill](https://agentskills.io/) for the Java Stellar SDK under `skills/`, plus Claude Code plugin manifests in `.claude-plugin/`. The skill gives AI coding agents concise, Stellar-specific guidance (transactions, operations, Horizon, Soroban, XDR/SCVal, and SEP protocols) when generating application code with `stellar-sdk`. ([#797](https://github.com/lightsail-network/java-stellar-sdk/pull/797))
- feat: add SEP-0046, SEP-0047, and SEP-0048 contract introspection support. New `ContractMeta`, `ContractSpec`, and `ContractInfo` wrappers under `org.stellar.sdk.contract` parse contract Wasm metadata and interface specs locally. `SorobanServer` adds `getContractWasm`, `getContractWasmByHash`, `getContractMeta`, `getContractSpec`, and `getContractInfo` for RPC-backed retrieval. ([#796](https://github.com/lightsail-network/java-stellar-sdk/pull/796))

## 3.0.0

This release contains the exact same content as 3.0.0-beta1. Below is the changelog since 2.2.3.

### Update
- fix: use OkHttp's public SSE factory for Horizon streams and force SSE requests to bypass caches. ([#791](https://github.com/lightsail-network/java-stellar-sdk/pull/791))
- feat: sort `ScMap` entries by key in `Scv.toMap` following Soroban runtime ordering rules, as the network requires `ScMap` keys to be in ascending order. `Scv.toMap` now accepts `Map<SCVal, SCVal>`; the previous `toMap(LinkedHashMap<SCVal, SCVal>)` overload is deprecated. ([#766](https://github.com/lightsail-network/java-stellar-sdk/pull/766))
- feat: add SEP-0051 support. ([#774](https://github.com/lightsail-network/java-stellar-sdk/pull/774))
- feat: add `closeTime`, `headerXdr`, and `metadataXdr` to `GetLatestLedgerResponse`. ([#768](https://github.com/lightsail-network/java-stellar-sdk/pull/768))
- chore: update various dependencies to the latest compatible versions. ([#786](https://github.com/lightsail-network/java-stellar-sdk/pull/786), [#790](https://github.com/lightsail-network/java-stellar-sdk/pull/790))
- docs: add more detailed API and XDR generator documentation. ([#783](https://github.com/lightsail-network/java-stellar-sdk/pull/783), [#784](https://github.com/lightsail-network/java-stellar-sdk/pull/784))
- chore: building the project from source now requires JDK 21 and Gradle 9.4.1. Published SDK artifacts still target Java 8 bytecode. ([#788](https://github.com/lightsail-network/java-stellar-sdk/pull/788), [#789](https://github.com/lightsail-network/java-stellar-sdk/pull/789))
- chore: bump generated XDR definitions to `stellar-xdr` v26.0, including the v25.0 changes introduced earlier in this release cycle. ([#769](https://github.com/lightsail-network/java-stellar-sdk/pull/769), [#781](https://github.com/lightsail-network/java-stellar-sdk/pull/781))

### Breaking changes
- refactor!: remove deprecated `StrKey` helpers `encodeEd25519PublicKey(AccountID)`, `encodeMuxedAccount(MuxedAccount)`, `decodeMuxedAccount(String)`, `encodeToXDRAccountId(String)`, and `encodeToXDRMuxedAccount(String)`; use `StrKey.encodeEd25519PublicKey(byte[])`, `org.stellar.sdk.MuxedAccount`, and `KeyPair#getXdrAccountId()` instead. ([#779](https://github.com/lightsail-network/java-stellar-sdk/pull/779))

## 3.0.0-beta1

### Update
- chore: re-release of `3.0.0-beta0`; no SDK changes. The prior tag failed to reach Maven Central because the release workflow still invoked the old `publishAggregationToCentralPortal` task name after the nmcp plugin switch.

## 3.0.0-beta0

### Update
- fix: use OkHttp's public SSE factory for Horizon streams and force SSE requests to bypass caches. ([#791](https://github.com/lightsail-network/java-stellar-sdk/pull/791))
- feat: sort `ScMap` entries by key in `Scv.toMap` following Soroban runtime ordering rules, as the network requires `ScMap` keys to be in ascending order. `Scv.toMap` now accepts `Map<SCVal, SCVal>`; the previous `toMap(LinkedHashMap<SCVal, SCVal>)` overload is deprecated. ([#766](https://github.com/lightsail-network/java-stellar-sdk/pull/766))
- feat: add SEP-0051 support. ([#774](https://github.com/lightsail-network/java-stellar-sdk/pull/774))
- feat: add `closeTime`, `headerXdr`, and `metadataXdr` to `GetLatestLedgerResponse`. ([#768](https://github.com/lightsail-network/java-stellar-sdk/pull/768))
- chore: update various dependencies to the latest compatible versions. ([#786](https://github.com/lightsail-network/java-stellar-sdk/pull/786), [#790](https://github.com/lightsail-network/java-stellar-sdk/pull/790))
- docs: add more detailed API and XDR generator documentation. ([#783](https://github.com/lightsail-network/java-stellar-sdk/pull/783), [#784](https://github.com/lightsail-network/java-stellar-sdk/pull/784))
- chore: building the project from source now requires JDK 21 and Gradle 9.4.1. Published SDK artifacts still target Java 8 bytecode. ([#788](https://github.com/lightsail-network/java-stellar-sdk/pull/788), [#789](https://github.com/lightsail-network/java-stellar-sdk/pull/789))
- chore: bump generated XDR definitions to `stellar-xdr` v26.0, including the v25.0 changes introduced earlier in this release cycle. ([#769](https://github.com/lightsail-network/java-stellar-sdk/pull/769), [#781](https://github.com/lightsail-network/java-stellar-sdk/pull/781))

### Breaking changes
- refactor!: remove deprecated `StrKey` helpers `encodeEd25519PublicKey(AccountID)`, `encodeMuxedAccount(MuxedAccount)`, `decodeMuxedAccount(String)`, `encodeToXDRAccountId(String)`, and `encodeToXDRMuxedAccount(String)`; use `StrKey.encodeEd25519PublicKey(byte[])`, `org.stellar.sdk.MuxedAccount`, and `KeyPair#getXdrAccountId()` instead. ([#779](https://github.com/lightsail-network/java-stellar-sdk/pull/779))

## 2.2.3

### Update
- fix: replace `commons-codec` Hex with pure-Java implementation in `Util` to fix `NoSuchMethodError` crash on Android API 24-27. ([#763](https://github.com/lightsail-network/java-stellar-sdk/pull/763))
- refactor!: remove `InvokeHostFunctionOperation.createStellarAssetContractOperationBuilder(Address, byte[])`, use `InvokeHostFunctionOperation.createContractOperationBuilder` instead. ([#764](https://github.com/lightsail-network/java-stellar-sdk/pull/764))

## 2.2.2

### Update
- fix: add stricter validation for Ed25519 Signed Payload. ([#751](https://github.com/lightsail-network/java-stellar-sdk/pull/751))
- fix: replace assert statements with explicit null checks in `Federation` class to ensure validation is not bypassed when assertions are disabled. ([#752](https://github.com/lightsail-network/java-stellar-sdk/pull/752))
- fix: add overflow check in `TimeBounds.expiresAfter()` to prevent integer overflow when timeout is too large. ([#753](https://github.com/lightsail-network/java-stellar-sdk/pull/753))
- fix: add validation for `ManageDataOperation` value length to ensure it does not exceed 64 bytes. ([#754](https://github.com/lightsail-network/java-stellar-sdk/pull/754))
- fix: use `StandardCharsets.UTF_8` explicitly when converting byte arrays to strings to ensure consistent behavior across different platforms. ([#756](https://github.com/lightsail-network/java-stellar-sdk/pull/756))
- refactor: use static initialization for `GsonSingleton` to ensure thread safety. ([#757](https://github.com/lightsail-network/java-stellar-sdk/pull/757))
- fix: use `commons-codec` for hex encoding/decoding in `Util` class to properly validate input and throw clear exceptions for invalid hex strings. ([#758](https://github.com/lightsail-network/java-stellar-sdk/pull/758))
- fix: improve XDR decoding security and correctness. ([#759](https://github.com/lightsail-network/java-stellar-sdk/pull/759))
  - Add decoding depth limit to prevent stack overflow (default: 200)
  - Add input length tracking to prevent DoS via oversized allocations
  - Validate variable-length array/opaque/string sizes before allocation
  - Validate variable-length types don't exceed declared max size
  - Validate fixed-length opaque/array sizes match declared size
  - Fix short read handling for opaque/string with proper padding
  - Remove incorrect auto-padding from read(byte[], int, int)
  - Reject unknown union discriminant values when no default arm
  - Validate boolean/optional flags are strictly 0 or 1 per RFC 4506
  - Fix EOF handling in single-byte read
  - Deprecate unsafe readIntArray/readFloatArray/readDoubleArray methods
- fix: prevent DoS attacks in `Federation` by limiting stellar.toml and federation response sizes to 100KB, adding proper timeouts, and handling UTF-8 BOM. ([#760](https://github.com/lightsail-network/java-stellar-sdk/pull/760))

## 2.2.1

### Update:
- fix: `KeyPair.fromPublicKey` now accepts any 32-byte public key, even if it is not a valid Ed25519 public key point (e.g., all zeros like `GAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAWHF`). Such keypairs can still be used for address representation but will throw `IllegalStateException` when attempting to verify signatures.

## 2.2.0

### Update:
- feat: add `AUTH_CLAWBACK_ENABLED_FLAG` to `AccountFlag`. ([#743](https://github.com/stellar/java-stellar-sdk/pull/743))
- fix: remove `diagnosticEventsXdr` from `org.stellar.sdk.responses.sorobanrpc.Events`. Use `GetTransactionResponse.diagnosticEventsXdr` and `GetTransactionsResponse.Transaction.diagnosticEventsXdr` instead. ([#744](https://github.com/stellar/java-stellar-sdk/pull/744))
- feat: add [SEP-45](https://github.com/stellar/stellar-protocol/blob/master/ecosystem/sep-0045.md) (Stellar Web Authentication for Contract Accounts) support. Check `Sep45Challenge` class for more details. ([#746](https://github.com/stellar/java-stellar-sdk/pull/746))
- chore: update outdated documentation.

## 2.1.0

### Update:
- feat: Add `endLedger` field to `GetEventsRequest`. ([#739](https://github.com/stellar/java-stellar-sdk/pull/739))

## 2.0.0

**This release adds support for Protocol 23.**

This release contains the exact same content as 2.0.0-beta3. Below is the changelog since 1.5.1.

### Update:
- feat: add `pollTransaction` method to `SorobanServer` to poll transaction status with retry strategy. ([#696](https://github.com/stellar/java-stellar-sdk/pull/696))
- feat: implement message signing and verification according to [SEP-53](https://github.com/stellar/stellar-protocol/blob/master/ecosystem/sep-0053.md), check `KeyPair.signMessage` and `KeyPair.verifyMessage` for more details. ([#698](https://github.com/stellar/java-stellar-sdk/pull/698))
- feat: add `isValidEd25519SecretSeed`, `isValidPreAuthTx` and `isValidSha256Hash` to `StrKey` class, these functions can be used to validate the corresponding strkey. ([#702](https://github.com/stellar/java-stellar-sdk/pull/702))
- feat: add med25519 public key support to `StrKey`. ([#702](https://github.com/stellar/java-stellar-sdk/pull/702))
- feat: add liquidity pool and claimable balance support to `StrKey`. ([#701](https://github.com/stellar/java-stellar-sdk/pull/701))
- feat: add muxed account, liquidity pool and claimable balance support to `Address` class. ([#703](https://github.com/stellar/java-stellar-sdk/pull/703))
- feat(SorobanServer): add `destinationMuxedId` to `InvokeHostFunctionOperationResponse.AssetContractBalanceChange`. ([#710](https://github.com/stellar/java-stellar-sdk/pull/710) and ([#705](https://github.com/stellar/java-stellar-sdk/pull/705)))
- feat(SorobanServer): add `events` field to `GetTransactionsResponse.Transaction` and `GetTransactionResponse`. ([#707](https://github.com/stellar/java-stellar-sdk/pull/707))
- feat(SorobanServer): add `oldestLedger`, `latestLedgerCloseTime` and `oldestLedgerCloseTime` fields to `GetEventsResponse`, and add `transactionIndex` and `operationIndex` fields to `GetEventsResponse.EventInfo`, check [Stellar RPC release log](https://github.com/stellar/stellar-rpc/releases/tag/v23.0.0-rc.1) for more information.
- feat(SorobanServer): add support for non-root authorization in `SorobanServer#simulateTransaction`. ([#708](https://github.com/stellar/java-stellar-sdk/pull/708))
- feat: add `isValidSignedPayload` to `StrKey` class, this function can be used to validate the ed25519 signed payload. ([#712](https://github.com/stellar/java-stellar-sdk/pull/712))
- feat: add `signExtraSignersPayload` to sign extra signers payloads in `Transaction` class. ([#713](https://github.com/stellar/java-stellar-sdk/pull/713))
- refactor: add balance id validation. ([#722](https://github.com/stellar/java-stellar-sdk/pull/722))
- fix: fix handling of transaction metadata versioning in `AssembledTransaction` class. ([#723](https://github.com/stellar/java-stellar-sdk/pull/723))
- refactor: add validation for asset issuer. ([#725](https://github.com/stellar/java-stellar-sdk/pull/725))
- refactor: add validation for liquidity pool ID length in `TrustLineAsset`. ([#726](https://github.com/stellar/java-stellar-sdk/pull/726))

### Breaking changes:
- chore: upgrade generated XDR definitions to Protocol 23. ([#699](https://github.com/stellar/java-stellar-sdk/pull/699))
- refactor!: the following functions in `StrKey` are marked as deprecated, they will be removed in the next major release; please refer to the documentation for each function to see the corresponding replacement functions: ([#702](https://github.com/stellar/java-stellar-sdk/pull/702))
    - `StrKey#encodeEd25519PublicKey(AccountID)`
    - `StrKey#encodeMuxedAccount(MuxedAccount)`
    - `StrKey#decodeMuxedAccount(String)`
    - `StrKey#encodeToXDRAccountId(String)`
    - `StrKey#encodeToXDRMuxedAccount(String)`
- refactor!: rename `readBytes` to `diskReadBytes` and update related methods in SorobanDataBuilder. ([#700](https://github.com/stellar/java-stellar-sdk/pull/700))
- refactor(HorizonServer)!: remove `numArchivedContracts` and `archivedContractsAmount` from `AssetResponse`. ([#704](https://github.com/stellar/java-stellar-sdk/pull/704))
- refactor(SorobanServer)!: `GetTransactionsResponse.Transaction#getDiagnosticEventsXdr()` and `GetTransactionsResponse.Transaction#parseDiagnosticEventsXdr()` has been marked as deprecated, they will be removed in Stellar RPC soon, use `GetTransactionsResponse.Transaction#getEvents()` instead. ([#706](https://github.com/stellar/java-stellar-sdk/pull/706))
- refactor(SorobanServer)!: remove deprecated `pagingToken` field from `GetEventsResponse.EventInfo`. ([#707](https://github.com/stellar/java-stellar-sdk/pull/707))
- refactor(SorobanServer)!: `inSuccessfulContractCall` in `GetEventsResponse.EventInfo` has been marked as deprecated, it will be removed in the next release. ([#707](https://github.com/stellar/java-stellar-sdk/pull/707))
- feat: add `org.stellar.sdk.SignerKey` for enhanced signer key handling. ([#712](https://github.com/stellar/java-stellar-sdk/pull/712))
    - `org.stellar.sdk.Signer` and `org.stellar.sdk.SignedPayloadSigner` has been removed, use `org.stellar.sdk.SignerKey` instead.
    - The `StrKey#encodeSignedPayload(SignedPayloadSigner)` and `StrKey#decodeSignedPayload(String)` methods now operate on raw `byte[]` instead of the `SignedPayloadSigner` object to provide more flexibility.
    - `KeyPair#fromXdrSignerKey()` and `KeyPair#getXdrSignerKey()` have been removed, use `org.stellar.sdk.SignerKey` instead.
    - The type of `TransactionPreconditions#extraSigners` has been changed from `List<org.stellar.sdk.xdr.SignerKey>` to `List<org.stellar.sdk.SignerKey>`.
    - The type of `SetOptionsOperation#signer` has been changed from `org.stellar.sdk.xdr.SignerKey` to `org.stellar.sdk.SignerKey`.
    - The type of `RevokeSignerSponsorshipOperation#signer` has been changed from `org.stellar.sdk.xdr.SignerKey` to `org.stellar.sdk.SignerKey`.

## 2.0.0-beta3

### Update
- fix: fix muxed account handling in `Address` class. ([#733](https://github.com/stellar/java-stellar-sdk/pull/733))

## 2.0.0-beta2

### Update:
- refactor: add validation for asset issuer. ([#725](https://github.com/stellar/java-stellar-sdk/pull/725))
- refactor: add validation for liquidity pool ID length in `TrustLineAsset`. ([#726](https://github.com/stellar/java-stellar-sdk/pull/726))
- fix: isolate Kotlin dependency to test scope. ([#731](https://github.com/stellar/java-stellar-sdk/pull/731))

## 2.0.0-beta1

### Update:
- feat: add `isValidSignedPayload` to `StrKey` class, this function can be used to validate the ed25519 signed payload. ([#712](https://github.com/stellar/java-stellar-sdk/pull/712))
- feat: add `signExtraSignersPayload` to sign extra signers payloads in `Transaction` class. ([#713](https://github.com/stellar/java-stellar-sdk/pull/713))
- refactor: add balance id validation. ([#722](https://github.com/stellar/java-stellar-sdk/pull/722))
- fix: fix handling of transaction metadata versioning in `AssembledTransaction` class. ([#723](https://github.com/stellar/java-stellar-sdk/pull/723))

### Breaking changes:
- feat: add `org.stellar.sdk.SignerKey` for enhanced signer key handling. ([#712](https://github.com/stellar/java-stellar-sdk/pull/712))
  - `org.stellar.sdk.Signer` and `org.stellar.sdk.SignedPayloadSigner` has been removed, use `org.stellar.sdk.SignerKey` instead.
  - The `StrKey#encodeSignedPayload(SignedPayloadSigner)` and `StrKey#decodeSignedPayload(String)` methods now operate on raw `byte[]` instead of the `SignedPayloadSigner` object to provide more flexibility.
  - `KeyPair#fromXdrSignerKey()` and `KeyPair#getXdrSignerKey()` have been removed, use `org.stellar.sdk.SignerKey` instead.
  - The type of `TransactionPreconditions#extraSigners` has been changed from `List<org.stellar.sdk.xdr.SignerKey>` to `List<org.stellar.sdk.SignerKey>`.
  - The type of `SetOptionsOperation#signer` has been changed from `org.stellar.sdk.xdr.SignerKey` to `org.stellar.sdk.SignerKey`.
  - The type of `RevokeSignerSponsorshipOperation#signer` has been changed from `org.stellar.sdk.xdr.SignerKey` to `org.stellar.sdk.SignerKey`.

## 2.0.0-beta0

### Update:
- feat: add `pollTransaction` method to `SorobanServer` to poll transaction status with retry strategy. ([#696](https://github.com/stellar/java-stellar-sdk/pull/696))
- feat: implement message signing and verification according to [SEP-53](https://github.com/stellar/stellar-protocol/blob/master/ecosystem/sep-0053.md), check `KeyPair.signMessage` and `KeyPair.verifyMessage` for more details. ([#698](https://github.com/stellar/java-stellar-sdk/pull/698))
- feat: add `isValidEd25519SecretSeed`, `isValidPreAuthTx` and `isValidSha256Hash` to `StrKey` class, these functions can be used to validate the corresponding strkey. ([#702](https://github.com/stellar/java-stellar-sdk/pull/702))
- feat: add med25519 public key support to `StrKey`. ([#702](https://github.com/stellar/java-stellar-sdk/pull/702))
- feat: add liquidity pool and claimable balance support to `StrKey`. ([#701](https://github.com/stellar/java-stellar-sdk/pull/701))
- feat: add muxed account, liquidity pool and claimable balance support to `Address` class. ([#703](https://github.com/stellar/java-stellar-sdk/pull/703))
- feat(SorobanServer): add `destinationMuxedId` to `InvokeHostFunctionOperationResponse.AssetContractBalanceChange`. ([#710](https://github.com/stellar/java-stellar-sdk/pull/710) and ([#705](https://github.com/stellar/java-stellar-sdk/pull/705)))
- feat(SorobanServer): add `events` field to `GetTransactionsResponse.Transaction` and `GetTransactionResponse`. ([#707](https://github.com/stellar/java-stellar-sdk/pull/707))
- feat(SorobanServer): add `oldestLedger`, `latestLedgerCloseTime` and `oldestLedgerCloseTime` fields to `GetEventsResponse`, and add `transactionIndex` and `operationIndex` fields to `GetEventsResponse.EventInfo`, check [Stellar RPC release log](https://github.com/stellar/stellar-rpc/releases/tag/v23.0.0-rc.1) for more information. 
- feat(SorobanServer): add support for non-root authorization in `SorobanServer#simulateTransaction`. ([#708](https://github.com/stellar/java-stellar-sdk/pull/708))

### Breaking changes:
- chore: upgrade generated XDR definitions to Protocol 23. ([#699](https://github.com/stellar/java-stellar-sdk/pull/699))
- refactor!: the following functions in `StrKey` are marked as deprecated, they will be removed in the next major release; please refer to the documentation for each function to see the corresponding replacement functions: ([#702](https://github.com/stellar/java-stellar-sdk/pull/702))
  - `StrKey#encodeEd25519PublicKey(AccountID)`
  - `StrKey#encodeMuxedAccount(MuxedAccount)`
  - `StrKey#decodeMuxedAccount(String)`
  - `StrKey#encodeToXDRAccountId(String)`
  - `StrKey#encodeToXDRMuxedAccount(String)`
- refactor!: rename `readBytes` to `diskReadBytes` and update related methods in SorobanDataBuilder. ([#700](https://github.com/stellar/java-stellar-sdk/pull/700))
- refactor(HorizonServer)!: remove `numArchivedContracts` and `archivedContractsAmount` from `AssetResponse`. ([#704](https://github.com/stellar/java-stellar-sdk/pull/704))
- refactor(SorobanServer)!: `GetTransactionsResponse.Transaction#getDiagnosticEventsXdr()` and `GetTransactionsResponse.Transaction#parseDiagnosticEventsXdr()` has been marked as deprecated, they will be removed in Stellar RPC soon, use `GetTransactionsResponse.Transaction#getEvents()` instead. ([#706](https://github.com/stellar/java-stellar-sdk/pull/706))
- refactor(SorobanServer)!: remove deprecated `pagingToken` field from `GetEventsResponse.EventInfo`. ([#707](https://github.com/stellar/java-stellar-sdk/pull/707))
- refactor(SorobanServer)!: `inSuccessfulContractCall` in `GetEventsResponse.EventInfo` has been marked as deprecated, it will be removed in the next release. ([#707](https://github.com/stellar/java-stellar-sdk/pull/707))

## 1.5.1

### Update:
- fix: avoid unnecessary padding during writing and reading of XDR data. ([#720](https://github.com/stellar/java-stellar-sdk/pull/720))

## 1.5.0

### Update:
- feat: change `XdrElement` interface to public. ([#694](https://github.com/stellar/java-stellar-sdk/pull/694))

## 1.4.0

### Update:
- feat: Add `getSACBalance` to `SorobanServer`. ([#691](https://github.com/stellar/java-stellar-sdk/pull/691))

## 1.3.1

### Update:
- fix: fix the issue where sending assets using `TransactionBuilder.buildPaymentToContractTransaction` fails when the sender's account is the same as the asset issuer's account. ([#685](https://github.com/stellar/java-stellar-sdk/pull/685))

## 1.3.0

### Update:
- feat: add support for SEP-35. ([#683](https://github.com/stellar/java-stellar-sdk/pull/683))

## 1.2.1

### Update:
- fix: remove `@NonNull` annotation from `startLedger` in request classes. ([#680](https://github.com/stellar/java-stellar-sdk/pull/680))

## 1.2.0

### Update:
- feat: add functions to send assets to contract address without relying on Stellar RPC. ([#677](https://github.com/stellar/java-stellar-sdk/pull/677))

## 1.1.0

In this release, we have significantly simplified the process of using the Java SDK to interact with Soroban contracts. 
You can now use stellar-contract-bindings to generate Java bindings for contracts and invoke them. 
Please visit [the GitHub repository](https://github.com/lightsail-network/stellar-contract-bindings) of stellar-contract-bindings for more information.

### Update
- feat: add `ContractClient` to simplify contract calls. ([#675](https://github.com/stellar/java-stellar-sdk/pull/675))
    
## 1.0.0

We are excited to announce the release of version 1.0.0 of the Java Stellar SDK! 
This marks a significant milestone in the project's development, representing the culmination 
of extensive work and valuable community feedback since the alpha and beta releases.

This version is identical in functionality to 1.0.0-rc0. If you are upgrading from an older version, 
please make sure to review the change logs of all previous versions in our [CHANGELOG.md](https://github.com/lightsail-network/java-stellar-sdk/blob/master/CHANGELOG.md), 
as there have been significant changes throughout the 1.0.0 development cycle.
We would like to express our sincere gratitude to everyone who provided feedback, 
reported issues, and contributed to making this release possible. 
Your involvement has been instrumental in shaping and improving the SDK.

This release marks our official adoption of semantic versioning, providing more predictability 
for future updates. Breaking changes will now only be introduced in major version updates.

There are two PRs here that demonstrate how to upgrade to the latest version; you can check them out if needed:
- https://github.com/stellar/kotlin-wallet-sdk/pull/155
- https://github.com/stellar/java-stellar-anchor-sdk/pull/1575

Please continue to share your experiences and report any issues you encounter. 
Your feedback remains vital for the continued improvement of the SDK.

## 1.0.0-rc0

The following are the changes since version 1.0.0-beta1. If you are upgrading from an older version,
please also refer to the change logs of previous versions, **especially [1.0.0-alpha0](https://github.com/lightsail-network/java-stellar-sdk/releases/tag/1.0.0-alpha0)**.

In addition, there are two PRs here that demonstrate how to upgrade to the latest version; you can check them out if needed:
- https://github.com/stellar/kotlin-wallet-sdk/pull/155
- https://github.com/stellar/java-stellar-anchor-sdk/pull/1575

### Update
- feat: add support for Soroban PRC's `getLedgers` API interface. ([#660](https://github.com/stellar/java-stellar-sdk/pull/660))
- fix: fix the data validation of `StrKey` class. ([#664](https://github.com/stellar/java-stellar-sdk/pull/664))

### Breaking changes
- refactor!: change the type of `AbstractTransaction.MIN_BASE_FEE` from `int` to `long`. ([#657](https://github.com/stellar/java-stellar-sdk/pull/657))
- refactor!: rename `TransactionPreconditions.isValid` to `TransactionPreconditions.validate`. ([#666](https://github.com/stellar/java-stellar-sdk/pull/666))
- refactor!: if seed is not present, calling `Keypair.sign` throws IllegalStateException. ([#662](https://github.com/stellar/java-stellar-sdk/pull/662))
- refactor!: `StrKeyException` has been removed, use `IllegalArgumentException` instead. When you call functions like `Keypair.fromAccountId`, this exception will also be thrown if invalid data is passed in. ([#663](https://github.com/stellar/java-stellar-sdk/pull/663))
- refactor!: `AssetCodeLengthInvalidException` has been removed, use `IllegalArgumentException` instead. ([#667](https://github.com/stellar/java-stellar-sdk/pull/667))
- refactor!: `MalformedAddressException` has been removed, use `IllegalArgumentException` instead. ([#668](https://github.com/stellar/java-stellar-sdk/pull/668))

## 1.0.0-beta1

The following are the changes since version 1.0.0-beta0. If you are upgrading from an older version,
please also refer to the change logs of previous versions, **especially [1.0.0-alpha0](https://github.com/lightsail-network/java-stellar-sdk/releases/tag/1.0.0-alpha0)**.

### Update
- refactor: refactor `SSEStream`, make it more reliable. ([#652](https://github.com/stellar/java-stellar-sdk/pull/652))
- refactor: add `pagingToken` back to `GetEventsResponse.EventInfo`. This is to ensure compatibility with older versions of Soroban-RPC. We still recommend using the `GetEventsResponse.cursor` field after upgrading Soroban-RPC. ([#655](https://github.com/stellar/java-stellar-sdk/pull/655))

## 1.0.0-beta0

**This is the first release that supports Protocol 22**. While the network has not upgraded yet, 
you can start integrating the new features into your codebase if you want a head start.

The following are the changes since version 1.0.0-alpha0. If you are upgrading from an older version, 
please also refer to the change logs of previous versions, **especially [1.0.0-alpha0](https://github.com/lightsail-network/java-stellar-sdk/releases/tag/1.0.0-alpha0)**.

### Update
- feat: support constructors in contract creation via `InvokeHostFunctionOperation.createContractOperationBuilder`.
- feat: add support for Soroban PRC's `getVersionInfo` API.
- feat: add `txHash` to `GetTransactionResponse` and `GetTransactionsResponse.Transaction`.

### Breaking changes
- refactor!: remove the constructor from `KeyPair`, use `KeyPair.fromSecretSeed` or `KeyPair.fromAccountId` instead.
- fix!: fix bug with signing auth entries in multi-sig scenarios.
- feat!: support constructors in contract creation via `InvokeHostFunctionOperation.createContractOperationBuilder`, the signature of the function has been changed.
- refactor!: remove `amount` and `numAccounts` from `AssetResponse`.
- refactor!: remove `cost` from `SimulateTransactionResponse`, the correct resource costs can now be retrieved from the `transactionData`.
- refactor!: remove `pagingToken` from `GetEventsResponse.EventInfo`, use `GetEventsResponse.cursor` instead.
- refactor!: The `protocolVersion` in the response is now represented as an `Integer`.

## 1.0.0-alpha0
We are thrilled to announce the release of version 1.0.0-beta0 for java-stellar-sdk, 
which has been in development for nearly a decade. This release marks a significant milestone in our journey, 
as we have made substantial changes and improvements to enhance the functionality and usability of our software.

Please be aware that this release introduces breaking changes. We understand that this may cause inconvenience, 
but we believe these changes are necessary to rectify past design decisions and lay a solid foundation for the 
project's future. We have been cautious about introducing breaking changes in previous releases, 
but we feel this is the right time to make these important adjustments.

If you encounter any issues or have questions regarding the changes, please don't hesitate to submit an 
issue on our GitHub repository. Alternatively, you can reach out to me directly on 
[the Stellar Dev Discord server](https://discord.com/channels/897514728459468821/1082043640140017664). 
We value your feedback and are committed to addressing any concerns you may have.

Moving forward, we will be adopting semantic versioning starting from the official release of this version. 
This means that breaking changes will only be introduced in major version updates, providing more 
stability and predictability for our users.

It's important to note that **this is an alpha release and should not be used in production environments**. 
The purpose of this release is to gather feedback, identify and address any remaining issues, 
and ensure the stability and reliability of the software before the official release.

We appreciate your understanding and support as we work towards delivering a more robust and efficient solution. 
Thank you for being a part of our community, and we look forward to your 
continued engagement as we shape the future of this project together.

### Update

- feat: add support for Soroban PRC's `getTransactions` and `getFeeStats` API.
- feat: add support for Horizon's `transaction_async` API.
- feat: optimize `RequestTimeoutException`, when a timeout occurs, if the server returns some information, you can read them.
- feat: add `Asset.createNonNativeAsset(String, String)` and `Asset.createNativeAsset()`.
- feat: add `MuxedAccount` class to represent a multiplexed account on Stellar's network.
- feat: Add `Server.loadAccount` to load the `Account` object used for building transactions, supporting `MuxedAccount`.
- feat: Add support for `MuxedAccount` to `SorobanServer.getAccount`.
- feat: `FeeBumpTransaction` supports transactions that include Soroban operations.
- feat: added a series of functions to parse xdr in the response.
- fix: When calling `TransactionBuilder.build()`, the Soroban resource fee will be included in the `fee` of the built transaction.
- fix: fix the issue where invoking `SorobanServer.prepareTransaction` for transactions that have already set `SorobanData` could result in unexpected high fees.
- chore: Display the original definition in the XDR class documentation.
- chore: add some examples, you can find them in the `examples` directory.
- chore: bump dependencies.

### Breaking changes
- refactor!: Refactored the handling of exceptions.
    - Moved the Exception classes to the `org.stellar.sdk.exception` and `org.stellar.sdk.federation.exception` packages.
    - Most of the exceptions inherit from `SdkException`, and `SdkException` inherits from `RuntimeException`. Please refer to the following link to understand why we use unchecked exceptions: [Why unchecked exceptions?](https://github.com/lightsail-network/java-stellar-sdk/blob/master/src/main/java/org/stellar/sdk/exception/package-info.java)
    - Renamed `SorobanRpcErrorResponse` to `SorobanRpcException`.
    - `FormatException` has been renamed to `StrKeyException`. When encode or decode strkey fails, `StrKeyFormatException` will be thrown.
    - Detailed the possible exceptions that may be thrown in the documentation.
    - In the previous code, there were instances where `RuntimeException` was directly thrown. We have now replaced these with more appropriate exceptions such as `IllegalArgumentException`.
- refactor!: removed the check for network passphrase in `Server`, which means we will no longer verify if the network passphrase of transactions matches that of the `Server`, `NetworkMismatchException` has been removed.
- refactor!: moved the Operation classes to the `org.stellar.sdk.operations` package.
- refactor!: `KeyPair.getSecretSeed` returns `null` if the keypair does not contain a secret key.
- refactor!: due to the lack of maintenance for `net.i2p.crypto:eddsa`, we have migrated to `org.bouncycastle:bcprov-jdk18on`. The constructor of `KeyPair` has changed, but you generally won't be affected by this change.
- refactor!: refactor asset classes. `LiquidityPoolParameters`, `LiquidityPoolConstantProductParameters`, `AssetTypePoolShare`, `LiquidityPoolShareChangeTrustAsset` and `LiquidityPoolShareTrustLineAsset` have been removed. Use `ChangeTrustAsset` and `TrustLineAsset` instead.
- refactor!: `Server.submitTransactionXdr` and `Server.submitTransaction` now return `TransactionResponse` instead of `SubmitTransactionResponse`. An exception will be thrown when the transaction submission fails. Please refer to the documentation for more information.
- refactor!: `Server.root()` now returns `RootRequestBuilder`.
- refactor!: In `AllowTrustOperation`, `authorizeToMaintainLiabilities` has been removed and the type of `authorize` has been changed to `TrustLineEntryFlag`. Please refer to the documentation for details.
- refactor!: Previously, operations could be constructed through many methods; now, we have standardized them. Here is an example, please refer to the documentation for more details:
  ```java
  ClawbackClaimableBalanceOperation op = ClawbackClaimableBalanceOperation.builder()
    .balanceId(balanceId)
    .sourceAccount(source)
    .build();
  ```
- refactor!: `TransactionBuilder.IncrementedSequenceNumberFunc` has been removed.
- refactor!: `Transaction.Builder` has been removed, use `TransactionBuilder` instead.
- refactor!: `Asset.getType()` returns `org.stellar.sdk.xdr.AssetType` instead of `String`.
- refactor!: `FeeBumpTransaction.Builder` has been removed, use `FeeBumpTransaction#createWithBaseFee(String, long, Transaction)` or `FeeBumpTransaction#createWithFee(String, long, Transaction)` instead.
- refactor!: `FeeBumpTransaction.getFeeAccount` has been removed, use `FeeBumpTransaction.getFeeSource` instead.
- refactor!: remove `AccountConverter`, this means that we no longer support disabling support for MuxedAccount.
- refactor!: refactor the way of constructing `Predicate.Or` and `Predicate.And`. The `inner` inside has been removed, and in its place are `left` and `right`, used to represent two predicates.
- refactor!: Refactored response classes.
  - Utilized wrapper classes, such as replacing `int` with `Integer`, `long` with `Long`, `boolean` with `Boolean`, etc.
  - If a field is a list, we now use `List` instead of `arrays`.
  - The types of some fields have been modified.
  - Removed some methods.
  - Some field names have been changed to maintain consistency with the Horizon API.
  - Removed all functions that return `Optional` value.
- refactor!: remove `rateLimitLimit`, `rateLimitRemaining`, and `rateLimitReset` from the `Response`. Horizon does not return these fields.
- refactor!: `TransactionBuilder#TransactionBuilder(Transaction)` has been removed, because the TransactionBuilder constructed from the transaction may be inconsistent with what the user expects.
- refactor!: remove `LiquidityPoolID`. Use `String` to represent the liquidity pool ID.
- refactor!: `LiquidityPoolWithdrawOperation#LiquidityPoolWithdrawOperation(AssetAmount, AssetAmount, String)` has been removed. Use `LiquidityPoolWithdrawOperation#LiquidityPoolWithdrawOperation(Asset, BigDecimal, Asset, BigDecimal, BigDecimal)` instead.
- refactor!: `LiquidityPoolDepositOperation#LiquidityPoolDepositOperation(AssetAmount, AssetAmount, Price, Price)` has been removed. Use `LiquidityPoolDepositOperation#LiquidityPoolDepositOperation(Asset, BigDecimal, Asset, BigDecimal, Price, Price)` instead.
- refactor!: the type of the following field has been changed from `String` to `BigDecimal`.
    - `ChangeTrustOperation.limit`
    - `ClawbackOperation.amount`
    - `CreateAccountOperation.startingBalance`
    - `CreateClaimableBalanceOperation.amount`
    - `CreatePassiveSellOfferOperation.amount`
    - `LiquidityPoolDepositOperation.maxAmountA` and `LiquidityPoolDepositOperation.maxAmountB`
    - `LiquidityPoolWithdrawOperation.amount`, `LiquidityPoolWithdrawOperation.minAmountA`, and `LiquidityPoolWithdrawOperation.minAmountB`
    - `ManageBuyOfferOperation.amount`
    - `ManageSellOfferOperation.amount`
    - `PathPaymentStrictReceiveOperation.sendMax` and `PathPaymentStrictReceiveOperation.destAmount`
    - `PathPaymentStrictSendOperation.sendAmount` and `PathPaymentStrictSendOperation.destMin`
    - `PaymentOperation.amount`
- refactor!: `TransactionPreconditions#TransactionPreconditions(LedgerBounds, Long, BigInteger, long, List, TimeBounds)` has been removed, use `TransactionPreconditions#TransactionPreconditions(TimeBounds, LedgerBounds, Long, BigInteger, long, List)` instead.
- refactor!: The `Federation` has been refactored, please use `Federation#resolveAddress(String)` and `Federation#resolveAccountId(String, String)` now.
- refactor!: Set the default value of `TransactionPreconditions.extraSigners` to `new ArrayList<>()`, it is not nullable.

## 0.44.1
### Update
- fix: fix `SSEStream` unpredictably throws unwanted `IOException("Canceled")`. ([#650](https://github.com/lightsail-network/java-stellar-sdk/pull/650))

## 0.44.0
### Update
- feat: add support for Soroban-RPC v21. ([#593](https://github.com/lightsail-network/java-stellar-sdk/pull/593))
- chore: include `org.stellar.sdk.xdr` in docs. ([#594](https://github.com/lightsail-network/java-stellar-sdk/pull/594))

## 0.43.2
### Update
- The generated XDR has been upgraded to match the upcoming Protocol 21, namely [stellar/stellar-xdr@v21.1](https://github.com/stellar/stellar-xdr/tree/v21.1). ([#590](https://github.com/lightsail-network/java-stellar-sdk/pull/590))

## 0.43.1
### Update
* Migrate the project from `stellar/java-stellar-sdk` to `lightsail-network/stellar-stellar-sdk`.
* Update `org.stellar.sdk.responses`, add missing fields. ([#570](https://github.com/lightsail-network/java-stellar-sdk/pull/570))
* Add `Asset.getContractId()` for calculating the id of the asset contract. ([#574](https://github.com/lightsail-network/java-stellar-sdk/pull/574))
* Publish the publication to Maven Central. ([#580](https://github.com/lightsail-network/java-stellar-sdk/pull/580))
* Build the project with JDK 21. ([#580](https://github.com/lightsail-network/java-stellar-sdk/pull/580))
* Optimize the way of parsing memo in `TransactionResponse`. ([#582](https://github.com/lightsail-network/java-stellar-sdk/pull/582))

## 0.43.0
### Update
* Support resource leeway parameter when simulating Soroban transactions. ([#561](https://github.com/stellar/java-stellar-sdk/pull/561))
* Support for the new, optional `diagnosticEventsXdr` field on the `SorobanServer.sendTransaction` method. ([#564](https://github.com/stellar/java-stellar-sdk/pull/564))
* Remove deprecated classes and methods. ([#565](https://github.com/stellar/java-stellar-sdk/pull/565))
* Fix the `hashCode` and `equals` methods in `Transaction` and `FeeBumpTransaction`. ([#566](https://github.com/stellar/java-stellar-sdk/pull/566))
* Add `TransactionBuilder#TransactionBuilder(Transaction)` constructor. ([#567](https://github.com/stellar/java-stellar-sdk/pull/567))
* Add `toString`, `hashCode`, and `equals` methods to most classes. ([#562](https://github.com/stellar/java-stellar-sdk/pull/562))
* Bump dependencies. ([#569](https://github.com/stellar/java-stellar-sdk/pull/569))

### Breaking changes
* Fix the `hashCode` and `equals` methods in `Transaction` and `FeeBumpTransaction`, now they will compare based on the `signatureBase()`. ([#566](https://github.com/stellar/java-stellar-sdk/pull/566))
* The types of the following fields have changed. ([#560](https://github.com/stellar/java-stellar-sdk/pull/560))
  | field                                   | before  | now  |
  | --------------------------------------- | ------- | ---- |
  | GetEventsRequest.startLedger            | String  | Long |
  | GetEventsResponse.EventInfo.ledger      | Integer | Long |
  | GetLatestLedgerResponse.protocolVersion | Integer | Long |
* The following classes and methods have been marked as deprecated in previous releases, and now they have been removed. ([#565](https://github.com/stellar/java-stellar-sdk/pull/565))
  * `AccountResponse.Signer#getAccountId()` has been removed, use `AccountResponse.Signer#getKey()` instead.
  * `OffersRequestBuilder#forAccount(String)` has been removed, use `OffersRequestBuilder#forSeller(String)` instead.
  * `RootResponse#getProtocolVersion()` has been removed, use `RootResponse#getCurrentProtocolVersion()` instead.
  * `SetOptionsOperationResponse#getSigner()` has been removed, use `SetOptionsOperationResponse#getSignerKey()` instead.
  * `Transaction.Builder` has been removed, use `TransactionBuilder` instead.
  * `TransactionBuilder#buildTimeBounds(long, long)` has been removed, use `TimeBounds#TimeBounds(long, long)` instead.
  * `TransactionBuilder#addTimeBounds(TimeBounds)` has been removed, use `TransactionBuilder#addPreconditions(TransactionPreconditions)` instead.

## 0.42.0
* Make `StrKey` public, this allows users to conveniently encode and decode Stellar keys to/from strings. ([#548](https://github.com/stellar/java-stellar-sdk/pull/548))
* Add support for muxed accounts in `PaymentOperationResponse`. ([#550](https://github.com/stellar/java-stellar-sdk/pull/550))
* Improve the reliability of `SSEStream`. Now, it will restart when necessary. ([#555](https://github.com/stellar/java-stellar-sdk/pull/555))
* Add the response code and body to `SubmitTransactionUnknownResponseException`. ([#556](https://github.com/stellar/java-stellar-sdk/pull/556))

### Breaking changes
* Update `LedgerResponse` and `AccountResponse`, remove outdated fields, and add missing fields. ([#549](https://github.com/stellar/java-stellar-sdk/pull/549))
* Use `Price` instead of `String` to represent prices. Change the type of `CreatePassiveSellOfferOperation.price`, `ManageBuyOfferOperation.price`, and `ManageBuyOfferOperation.price` from `String` to `Price`, this fixes the issue of incorrect operations parsed in certain specific scenarios. ([#554](https://github.com/stellar/java-stellar-sdk/pull/554))
* Update the SDK to the stable Protocol 20 release: [#553](https://github.com/stellar/java-stellar-sdk/pull/553)
    - The `BumpFootprintExpirationOperation` is now `ExtendFootprintTTLOperation` and its `ledgersToExpire` field is now named `extendTo`, but it serves the same purpose.
    - The `InvokeHostFunctionOperation.createTokenContractOperationBuilder` is now `InvokeHostFunctionOperation.createStellarAssetContractOperationBuilder`.
    - `SorobanDataBuilder.setRefundableFee` is now `setResourceFee`.
    - The RPC endpoint structure has changed, check [#552](https://github.com/stellar/java-stellar-sdk/issues/552) for more details.

## 0.41.1
* Add `org.stellar.sdk.spi.SdkProvider`, users can implement this interface to provide their own implementation of the SDK. We provide an [Android specific implementation](https://github.com/stellar/java-stellar-sdk-android-spi), if you are integrating this SDK into an Android project, be sure to check it out. ([#543](https://github.com/stellar/java-stellar-sdk/pull/543))
* Fix issues where the validity of the encoded strkey is not verified in certain scenarios. ([#541](https://github.com/stellar/java-stellar-sdk/pull/541))
* Fix the issue of javadocJar not including documentation. ([#539](https://github.com/stellar/java-stellar-sdk/pull/539))
* Publish sourcesJar to the GitHub Release page. ([#539](https://github.com/stellar/java-stellar-sdk/pull/539))

## 0.41.0
* Add support for Soroban Preview 11. ([#530](https://github.com/stellar/java-stellar-sdk/pull/530))
* New effects have been added to support Protocol 20 (Soroban) ([#535](https://github.com/stellar/java-stellar-sdk/pull/535)):
  - `ContractCredited` occurs when a Stellar asset moves into its corresponding Stellar Asset Contract instance
  - `ContractDebited` occurs when a Stellar asset moves out of its corresponding Stellar Asset Contract instance
* Add helper functions to sign authorization entries. ([#537](https://github.com/stellar/java-stellar-sdk/pull/537))

### Breaking changes
* Bump dependencies & Remove unnecessary dependencies like guava. ([#523](https://github.com/stellar/java-stellar-sdk/pull/523))
* No longer provide a shadow jar that contains embedded, relocated third-party dependencies.  ([#528](https://github.com/stellar/java-stellar-sdk/issues/528))
  Instead the default `stellar-sdk.jar` and the `com.github.stellar:java-stellar-sdk:{version}` dependency are now packaged 
  as 'thin library' jar, having no embedded dependencies. 
  - if your project used `stellar-sdk.jar` directly on classpath loader, will need to obtain the `.jar` for each dependency version listed in `build.gradle.kts`
    and include all in your project classpath, or consider downloading the 'uber' jar from the published artifacts on repo 
    `https://jitpack.io/com/github/stellar/java-stellar-sdk/{version}/java-stellar-sdk-{version}-uber.jar`
  - if your project utilizes dependency management for build such as gradle/maven, then you can choose from the following artifacts 
    using the dependency classifier:
     ```kotlin
    implementation("com.github.stellar:java-stellar-sdk:{version}") // thin jar
    implementation("com.github.stellar:java-stellar-sdk:{version}:uber") // uber jar
    implementation("com.github.stellar:java-stellar-sdk:{version}:javadoc") // javadoc jar
    implementation("com.github.stellar:java-stellar-sdk:{version}:sources") // sources jar
    ```
    
  - When using the 'thin' jar in dependency management, it will automatically fetch dependencies transitively. 
    If your project declares dependencies that are also declared here, then your project will override 
    the preferences of this project and may cause runtime conflict.
    
  - When using the 'uber' jar in dependency management or as `.jar` in classpath , be aware that it does not relocate the dependent packages.
     
* `Utils.claimableBalanceIdToXDR` and `Utils.xdrToClaimableBalanceId` have been removed. ([#503](https://github.com/stellar/java-stellar-sdk/pull/503))
* The types of the following fields have changed. ([#498](https://github.com/stellar/java-stellar-sdk/pull/498))
  | field                                     | before | now        |
  | ----------------------------------------- | ------ | ---------- |
  | LedgerBounds.minLedger                    | int    | long       |
  | LedgerBounds.maxLedger                    | int    | long       |
  | MemoId.id                                 | long   | BigInteger |
  | TimeBounds.minTime                        | long   | BigInteger |
  | TimeBounds.maxTime                        | long   | BigInteger |
  | TransactionBuilder.baseFee                | int    | long       |
  | TransactionPreconditions.TIMEOUT_INFINITE | long   | BigInteger |
  | TransactionPreconditions.minSeqAge        | Long   | BigInteger |
  | TransactionPreconditions.minSeqLedgerGap  | int    | long       |

## 0.41.0-beta.3
* Fix the bug in Transaction.isSorobanTransaction to accommodate BumpFootprintExpirationOperation. ([#518](https://github.com/stellar/java-stellar-sdk/pull/518))

## 0.41.0-beta.0
* Add support for Soroban Preview 10. ([#490](https://github.com/stellar/java-stellar-sdk/issues/490))
* Correct the data type of certain fields to store the expected design values. ([#497](https://github.com/stellar/java-stellar-sdk/pull/497))
* Add source account comparison to `ClawbackClaimableBalanceOperation`, `LiquidityPoolWithdrawOperation`, and `LiquidityPoolDepositOperation` for equality check. ([#484](https://github.com/stellar/java-stellar-sdk/pull/484))
* Add basic implementation of `liquidity_pools?account` ([#426](https://github.com/stellar/java-stellar-sdk/pull/426))

## 0.40.1
* Fix the issue of unable to parse liquidity_pool_revoked effect properly. ([#521](https://github.com/stellar/java-stellar-sdk/pull/521))
* Define cursor, order and limit in AssetsRequestBuilder object. ([#522](https://github.com/stellar/java-stellar-sdk/pull/522))
* Add basic implementation of liquidity_pools?account ([#426](https://github.com/stellar/java-stellar-sdk/pull/426))
* Add source account comparison to `ClawbackClaimableBalanceOperation`, `LiquidityPoolWithdrawOperation`, and `LiquidityPoolDepositOperation` for equality check. ([#484](https://github.com/stellar/java-stellar-sdk/pull/484))

## 0.40.0
* Add strkey support for contract ids ([#471](https://github.com/stellar/java-stellar-sdk/pull/471))
* Fix NPE in `KeyPair.equals()` method ([#474](https://github.com/stellar/java-stellar-sdk/pull/474))
* Avoid to have unexpected exception on status code 429 TooManyRequests ([#433](https://github.com/stellar/java-stellar-sdk/pull/433))

## 0.39.0

* Add SubmitTransactionResponse.ResultCodes.innerTransactionResultCode ([#466](https://github.com/stellar/java-stellar-sdk/pull/466)) 

## 0.38.0

* Fix android crashing related to okhttp3 ([#457](https://github.com/stellar/java-stellar-sdk/pull/457))

## 0.37.2

* Fix the deployment CI that uploads the jar to the GitHub release [2]. ([#453](https://github.com/stellar/java-stellar-sdk/pull/453))

## 0.37.1

* Fix the deployment CI that uploads the jar to the GitHub release. ([#452](https://github.com/stellar/java-stellar-sdk/pull/452))

## 0.37.0

* Fix missing `auth_clawback_enabled` field in AccountResponse class. ([#449](https://github.com/stellar/java-stellar-sdk/pull/449))

## 0.36.0

* Fix bug in `KeyPair.fromSecretSeed(char[] seed)`. ([#447](https://github.com/stellar/java-stellar-sdk/pull/447))
* Shade kotlin dependencies to prevent 'Duplicate class' errors. ([#448](https://github.com/stellar/java-stellar-sdk/pull/448))

## 0.35.0

* Update JDK compatibility version from Java 1.6 to Java 1.8 and bump the version of few libraries ([#444](https://github.com/stellar/java-stellar-sdk/pull/444)):
  * com.squareup.okhttp3 from `v3.11.0` to `v4.10.0`. 
  * commons-io:commons-io from `v2.6` to `v2.11.0`.
  * junit:junit from `v4.12` to `v4.13.2`.
  * org.threeten:threetenbp from `v1.4.4` to `v1.6.0`.
  * org.mockito:mockito-core from `v2.21.0` to `v4.6.1`.
  * javax.xml.bind:jaxb-api from `v2.3.0` to `v2.3.1`.

## 0.34.2

* Bump gson version from `v2.8.5` to `v2.9.0`. ([#443](https://github.com/stellar/java-stellar-sdk/pull/443))

## 0.34.1

* Fix the `Sep10Challenge.verifyTransactionSignatures` method to handle/ignore signers that are not ed25519 compliant. ([#440](https://github.com/stellar/java-stellar-sdk/pull/440))

## 0.34.0
* Add memo to `Sep10Challenge.newChallenge()` and `Sep10Challenge.readChallengeTransaction`. ([#435](https://github.com/stellar/java-stellar-sdk/pull/435))

## 0.33.0 
* Update TransactionResponse to include new Protocol 19 Preconditions ([#428](https://github.com/stellar/java-stellar-sdk/pull/428)).
* Fix asset compare to when asset code are equals ([#424](https://github.com/stellar/java-stellar-sdk/pull/424)).
* LiquidityPoolIDDeserializer is missing from the PageDeserializer. ([#422](https://github.com/stellar/java-stellar-sdk/pull/422))

## 0.32.0

* Update XDR definitions and auto-generated classes to support upcoming protocol 19 release ([#416](https://github.com/stellar/java-stellar-sdk/pull/416)).
* Extend StrKey implementation to handle [CAP 40 Payload Signer](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0040.md).
* Extended Transaction submission settings, additional new Preconditions can be added now, refer to [CAP 21 Transaction Preconditions](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0021.md).

### Breaking changes

* org.stellar.sdk.Transaction.Builder
  * deprecated `addTimeBounds()` use `addPreconditions()` instead
  * deprecated `setTimeout()` use `addPreconditions()` instead
  * deprecated `Transaction.Builder` use TransactionBuilder instead
* org.stellar.sdk.Transaction
  * `getSignatures()` returns an ImmutableList of signatures, do NOT add signatures to the collection returned.
    use `addSignature(DecoratedSignature signature)` instead.

## 0.31.0

* Fixed NPE on TrustlineCreatedEffectResponse.getAsset() for liquidity pool asset type.
  Consolidated Asset factory creation pattern, made consistent for all asset types including native, alpha4, alpha12, liquidity pool shares.
  ([#398](https://github.com/stellar/java-stellar-sdk/pull/398)).

### Breaking changes
* org.stellar.sdk.Asset.createNonNativeAsset() is now private. ([#398](https://github.com/stellar/java-stellar-sdk/pull/398)).
* org.stellar.sdk.responses.effects.TrustlineCUDResponse, removed non-default public constructor, it wasn't needed. ([#398](https://github.com/stellar/java-stellar-sdk/pull/398)).
* Muxed accounts are now supported by default. Previously we added opt in support for muxed accounts. But now we are changing the default behavior so that muxed accounts are rendered using their 'M' address encoding ([#399](https://github.com/stellar/java-stellar-sdk/pull/399)).

## 0.30.0

* Fix missing Liquidity Pool ID in AccountResponse Balance ([#379](https://github.com/stellar/java-stellar-sdk/pull/379)).
* Fix null pointer when calling ChangeTrustOperationResponse.getAsset() for LiquidityPool trust line ([#378](https://github.com/stellar/java-stellar-sdk/pull/378)).
* Changed the access modifiers of the inner static classes of `AccountResponse` to public ([#390](https://github.com/stellar/java-stellar-sdk/pull/390)).
* Use the new ClaimableBalance Predicate AbsBeforeEpoch field to avoid parsing errors on potential large dates in AbsBefore ([#394](https://github.com/stellar/java-stellar-sdk/pull/394)).

### Breaking changes
* Changed offer ids to be represented in requests and response models as long data type. ([#386](https://github.com/stellar/java-stellar-sdk/pull/386)).
* Changed all *MuxedId* attributes to be of data type `java.math.BigInteger` in request and response models ([#388](https://github.com/stellar/java-stellar-sdk/pull/388)).

## 0.29.0

* Fixed bug in parsing liquidity pool operation and effect responses ([#373](https://github.com/stellar/java-stellar-sdk/pull/373)).

## 0.28.0

* Added support for 'client_domain' ManageData operations in SEP 10 challenges ([#368](https://github.com/stellar/java-stellar-sdk/pull/368)).

## 0.27.1-beta

* Add 5 minute grace period to SEP-10 challenge parsing function ([#366](https://github.com/stellar/java-stellar-sdk/pull/366)).

## 0.27.0-beta

* Add AMM support for [CAP38](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0038.md) ([#359](https://github.com/stellar/java-stellar-sdk/pull/359)).

## 0.26.0

* Add opt-in support for [SEP23](https://github.com/stellar/stellar-protocol/blob/master/ecosystem/sep-0023.md) M-strkeys for `MuxedAccount`s
* Add `getClaimableBalanceId()` method to `Transaction` class which returns the claimable balance id for a given operation.
* Add support for additional _muxed and _muxed_id optional fields in Horizon's JSON responses (available since Horizon 2.4, following what's described in SEP 23).

## 0.25.0

* Added TransactionsRequestBuilder.forClaimableBalance(), and OperationsRequestBuilder.forClaimableBalance().
* Added support for new `accounts`, `balances`, `claimable_balances_amount`, and `num_claimable_balances` fields on Assets.

## 0.24.0

### Deprecations

* Operation `allow_trust` is deprecated in favor of `set_trust_line_flags` (although it will still be supported by the network)

* Effects `trustline_authorized`, `trustline_authorized_to_maintain_liabilities` and `trustline_deauthorized` are deprecated in favor of `trustline_flags_updated`. Note how we intentionally didn't add a new `trustline_authorized_clawback_enabled` effect.

For uniformity, the `allow_trust` operation will start producing `trustline_flags_updated` from this release.

For now `trustline_authorized`, `trustline_authorized_to_maintain_liabilities` and `trustline_deauthorized` will continue to be emitted as a result of the `allow_trust` operation but in the future we may stop doing so.


Deprecated | New class
-|-
`org.stellar.sdk.AllowTrustOperation`                                                      | `org.stellar.sdk.SetTrustlineFlagsOperation`
`org.stellar.sdk.responses.operations.AllowTrustOperationResponse`                         | `org.stellar.sdk.responses.operations.SetTrustLineFlagsOperationResponse`
`org.stellar.sdk.responses.effects.TrustlineAuthorizedEffectResponse`                      | `org.stellar.sdk.responses.effects.TrustlineFlagsUpdatedEffectResponse`
`org.stellar.sdk.responses.effects.TrustlineAuthorizedToMaintainLiabilitiesEffectResponse` | `org.stellar.sdk.responses.effects.TrustlineFlagsUpdatedEffectResponse`
`org.stellar.sdk.responses.effects.TrustlineDeauthorizedEffectResponse`                    | `org.stellar.sdk.responses.effects.TrustlineFlagsUpdatedEffectResponse`


### Changes

## New Operations

* `clawback` implemented in `org.stellar.sdk.ClawbackOperation` claws back a trustline from a given asset holder.

* `clawback_claimable_balance` implemented in `org.stellar.sdk.ClawbackClaimableBalanceOperation` claws back a claimable balance.

* `set_trust_line_flags` implemented in `org.stellar.sdk.SetTrustlineFlagsOperation` modifies a trustline's flags. This operation should be used instead of `org.stellar.sdk.AllowTrustOperation`.

## New effects

* `trustline_flags_updated` implemented in `org.stellar.sdk.responses.effects.TrustlineFlagsUpdatedEffectResponse`, with the following fields:
  * Asset fields (like explained in the operations above):
    * `asset_type`
    * `asset_code`
    * `asset_issuer`
  * `trustor` - account whose trustline the effect refers to
  * `authorized_flag` - true to indicate the flag is set, field ommited if not set
  * `authorized_to_maintain_liabilites` - true to indicate the flag is set, field ommited if not set
  * `clawback_enabled_flag` - true to indicate that the flag is set, field ommitted if not set


* `claimable_balance_clawed_back` implemented in `org.stellar.sdk.responses.effects.ClaimableBalanceClawedBackEffectResponse`, with the following fields:
  * `balance_id` - claimable balance identifer of the claimable balance clawed back

## 0.23.0
### Breaking change
- Updates the SEP-10 utility function parameters to support [SEP-10 v3.1](https://github.com/stellar/stellar-protocol/commit/6c8c9cf6685c85509835188a136ffb8cd6b9c11c) [(#319)](https://github.com/stellar/java-stellar-sdk/pull/319)
  - A new required `webAuthDomain` parameter was added to the following functions
    - `Sep10Challenge#newChallenge(KeyPair, Network, String, String, String, TimeBounds)`
    - `Sep10Challenge#readChallengeTransaction(String, String, Network, String, String)`
    - `Sep10Challenge#readChallengeTransaction(String, String, Network, String[], String)`
    - `Sep10Challenge#verifyChallengeTransactionSigners(String, String, Network, String, String, Set)`
    - `Sep10Challenge#verifyChallengeTransactionSigners(String, String, Network, String[], String, Set)`
    - `Sep10Challenge#verifyChallengeTransactionThreshold(String, String, Network, String[], String, int, Set)`
    - `Sep10Challenge#verifyChallengeTransactionThreshold(String, String, Network, String, String, int, Set)`
  - The `webAuthDomain` parameter is expected to match the value of the Manage Data operation with the 'web_auth_domain' key, if present.

## 0.22.1
- Fix several bugs in revoke operations. ([#317](https://github.com/stellar/java-stellar-sdk/pull/317))
    
## 0.22.0
- The XDR classes have been regenerated using the latest version of xdrgen which provides the following two features:

    - Builder static inner classes to unions and structs
    - Constructors for typedefs

## 0.21.2
- Update challenge transaction helpers for SEP-0010 v3.0.0. ([#308](https://github.com/stellar/java-stellar-sdk/pull/308))
- Fix the decoding of `balanceId` in `org.stellar.sdk.ClaimClaimableBalanceOperation`. ([#310](https://github.com/stellar/java-stellar-sdk/pull/310))

## 0.21.1
- Fix NullPointerException in `org.stellar.sdk.responses.operations.RevokeSponsorshipOperationResponse` accessor methods.

## 0.21.0

### Breaking change
- Change the type of `offerId` from **java.lang.Integer** to **java.lang.Long** to align with the 64-bit size of offer IDs. ([#303](https://github.com/stellar/java-stellar-sdk/pull/303)).

    This change affects the following fields:
    - org.stellar.sdk.responses.operations.CreatePassiveSellOfferOperationResponse.offerId
    - org.stellar.sdk.responses.operations.ManageBuyOfferOperationResponse.offerId
    - org.stellar.sdk.responses.operations.ManageSellOfferOperationResponse.offerId

## 0.20.0
* Update challenge transaction helpers for SEP-0010 v2.1.0. ([#300](https://github.com/stellar/java-stellar-sdk/pull/300)).
    - Remove verification of domain name.
    - Allow additional manage data operations that have the source account set as the server key.

## 0.19.0

### Add

- Add support for claimable balances ([#295](https://github.com/stellar/java-stellar-sdk/pull/295)).
Extend server class to allow loading claimable balances from Horizon. The following functions are available:

```
server.claimableBalances();
server.claimableBalances().forClaimant(claimant);
server.claimableBalances().forSponsor(sponsorId);
server.claimableBalances().forAsset(asset);
server.claimableBalances().claimableBalance(balanceId);
```
-  Add the following attributes to `AccountResponse` ([#295](https://github.com/stellar/java-stellar-sdk/pull/295)):
    * `Optional<String> getSponsor()`
    * `Integer getNumSponsoring()`
    * `Integer getNumSponsored()`

- Add the optional attribute `Optional<String> getSponsor()` to `AccountResponse.Signer`, `AccountResponse.Balance`, `ClaimableBalanceResponse`, and `OfferResponse` ([#295](https://github.com/stellar/java-stellar-sdk/pull/295)).

- Add `sponsor` filtering support for `offers` and `accounts` ([#295](https://github.com/stellar/java-stellar-sdk/pull/295)).
    * `server.offers().forSponsor(accountID)`
    * `server.accounts().forSponsor(accountID)`

- Extend operation responses to support new operations ([#295](https://github.com/stellar/java-stellar-sdk/pull/295)).
    * `create_claimable_balance` with the following fields:
        * `asset` - asset available to be claimed (in canonical form),
        * `amount` - amount available to be claimed,
        * `claimants` - list of claimants with predicates (see below):
            * `destination` - destination account ID,
            * `predicate` - predicate required to claim a balance (see below).
    * `claim_claimable_balance` with the following fields:
        * `balance_id` - unique ID of balance to be claimed,
        * `claimant` - account ID of a claimant.
    * `begin_sponsoring_future_reserves` with the following fields:
        * `sponsored_id` - account ID for which future reserves will be sponsored.
    * `end_sponsoring_future_reserves` with the following fields:
        * `begin_sponsor` - account sponsoring reserves.
    * `revoke_sponsorship` with the following fields:
        * `account_id` - if account sponsorship was revoked,
        * `claimable_balance_id` - if claimable balance sponsorship was revoked,
        * `data_account_id` - if account data sponsorship was revoked,
        * `data_name` - if account data sponsorship was revoked,
        * `offer_id` - if offer sponsorship was revoked,
        * `trustline_account_id` - if trustline sponsorship was revoked,
        * `trustline_asset` - if trustline sponsorship was revoked,
        * `signer_account_id` - if signer sponsorship was revoked,
        * `signer_key` - if signer sponsorship was revoked.

- Extend effect responses to support new effects ([#295](https://github.com/stellar/java-stellar-sdk/pull/295)).
    * `claimable_balance_created` with the following fields:
        * `balance_id` - unique ID of claimable balance,
        * `asset` - asset available to be claimed (in canonical form),
        * `amount` - amount available to be claimed.
    * `claimable_balance_claimant_created` with the following fields:
        * `balance_id` - unique ID of a claimable balance,
        * `asset` - asset available to be claimed (in canonical form),
        * `amount` - amount available to be claimed,
        * `predicate` - predicate required to claim a balance (see below).
    * `claimable_balance_claimed` with the following fields:
        * `balance_id` - unique ID of a claimable balance,
        * `asset` - asset available to be claimed (in canonical form),
        * `amount` - amount available to be claimed,
    * `account_sponsorship_created` with the following fields:
        * `sponsor` - sponsor of an account.
    * `account_sponsorship_updated` with the following fields:
        * `new_sponsor` - new sponsor of an account,
        * `former_sponsor` - former sponsor of an account.
    * `account_sponsorship_removed` with the following fields:
        * `former_sponsor` - former sponsor of an account.
    * `trustline_sponsorship_created` with the following fields:
        * `sponsor` - sponsor of a trustline.
    * `trustline_sponsorship_updated` with the following fields:
        * `new_sponsor` - new sponsor of a trustline,
        * `former_sponsor` - former sponsor of a trustline.
    * `trustline_sponsorship_removed` with the following fields:
        * `former_sponsor` - former sponsor of a trustline.
    * `claimable_balance_sponsorship_created` with the following fields:
        * `sponsor` - sponsor of a claimable balance.
    * `claimable_balance_sponsorship_updated` with the following fields:
        * `new_sponsor` - new sponsor of a claimable balance,
        * `former_sponsor` - former sponsor of a claimable balance.
    * `claimable_balance_sponsorship_removed` with the following fields:
        * `former_sponsor` - former sponsor of a claimable balance.
    * `signer_sponsorship_created` with the following fields:
        * `signer` - signer being sponsored.
        * `sponsor` - signer sponsor.
    * `signer_sponsorship_updated` with the following fields:
        * `signer` - signer being sponsored.
        * `former_sponsor` - the former sponsor of the signer.
        * `new_sponsor` - the new sponsor of the signer.
    * `signer_sponsorship_removed` with the following fields:
        * `former_sponsor` - former sponsor of a signer.

### Breaking changes

* Replace `Sep10Challenge.newChallenge()`'s `String anchorName` parameter with `String domainName` 
* Add `String domainName` parameter to `Sep10Challenge.readChallengeTransaction()`, `Sep10Challenge.verifyChallengeTransactionSigners()`, and `Sep10Challenge.verifyChallengeTransactionThreshold()`

SEP-10 now requires clients to verify the `SIGNING_KEY` included in the TOML file of the service requiring authentication is used to sign the challenge and that the challenge's Manage Data operation key includes the requested service's home domain. These checks ensure the challenge cannot be used in a relay attack.

The breaking changes described above support the added SEP-10 2.0 requirements for both servers and clients.

## 0.18.0

* Generate V1 transaction envelopes when constructing new Transaction instances ([#285](https://github.com/stellar/java-stellar-sdk/pull/285/files)).
* Allow FeeBumpTransaction instances to wrap V0 transactions ([#285](https://github.com/stellar/java-stellar-sdk/pull/285/files)).

## 0.17.0

* Rollback support for SEP23 (Muxed Account StrKey) ([#282](https://github.com/stellar/java-stellar-sdk/pull/282)).

## 0.16.0

* Update XDR definitions and auto-generated classes to support upcoming protocol 13 release ([#276](https://github.com/stellar/java-stellar-sdk/pull/276)).
* Extend StrKey implementation to handle [CAP 27 Muxed Accounts](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0027.md) ([#276](https://github.com/stellar/java-stellar-sdk/pull/276)).
* Update `TransactionResponse` to include new fields which are relevant to [CAP 15 Fee-Bump Transactions](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0015.md) ([#275](https://github.com/stellar/java-stellar-sdk/pull/275)).
* Update `AccountResponse.Balance`, `AllowTrustOperationResponse`, and create `TrustlineAuthorizedToMaintainLiabilitiesEffectResponse` to support [CAP 18 Fine-Grained Control of Authorization](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0018.md) ([#274](https://github.com/stellar/java-stellar-sdk/pull/274)).
* Add `FeeBumpTransaction` and `FeeBumpTransaction.Builder` for parsing and creating [CAP 15 Fee-Bump Transactions](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0015.md) ([#278](https://github.com/stellar/java-stellar-sdk/pull/278)).
* Add methods to `Server` for submitting [CAP 15 Fee-Bump Transactions](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0015.md) ([#278](https://github.com/stellar/java-stellar-sdk/pull/278)).
* Update SEP 10 implementation to reject fee-bump transactions and transactions with multiplexed addresses ([#278] (https://github.com/stellar/java-stellar-sdk/pull/278)).
* Update SEP 29 implementation to handle bump transactions ([#278](https://github.com/stellar/java-stellar-sdk/pull/278)).


## 0.15.0

- Add SEP0029 (memo required) support. (https://github.com/stellar/java-stellar-sdk/issues/272)

  Extends `Server.submitTransaction` to always run a memo required check before
  sending the transaction.  If any of the destinations require a memo and the
  transaction doesn't include one, then an `AccountRequiresMemoError` will be thrown.

  You can skip this check by passing a true `skipMemoRequiredCheck` value to `Server.submitTransaction`:

  ```
  server.submitTransaction(tx, true)
  ```

  The check runs for each operation of type:
   - `payment`
   - `pathPaymentStrictReceive`
   - `pathPaymentStrictSend`
   - `mergeAccount`

  If the transaction includes a memo, then memo required checking is skipped.

  See [SEP0029](https://github.com/stellar/stellar-protocol/blob/master/ecosystem/sep-0029.md) for more information about memo required check.

## 0.14.0

* Update challenge transaction helpers for SEP-10 v1.3.0 (https://github.com/stellar/java-stellar-sdk/issues/263).
* Add support for /accounts end-point with ?signer and ?asset filters (https://github.com/stellar/java-stellar-sdk/issues/261).
* Add support for /offers end-point with query parameters (https://github.com/stellar/java-stellar-sdk/issues/261).
* Regenerate the XDR definitions to include MetaV2 support (https://github.com/stellar/java-stellar-sdk/issues/261).

## 0.13.0

* Horizon v0.24.0 added a `fee_charged` and `max_fee` object with information about max bid and actual fee paid for each transaction.
* We are removing ``*_all_accepted_fee` fields in favor of the new keys, making it easier for people to understand the meaning the fields.

## 0.12.0

* Represent memo text contents as bytes because a memo text may not be valid UTF-8 string (https://github.com/stellar/java-stellar-sdk/issues/257).
* Validate name length when constructing org.stellar.sdk.ManageDataOperation instances.
* Validate home domain length when constructing org.stellar.sdk.SetOptionsOperation instances.

## 0.11.0

* Fix bug in `org.stellar.sdk.requests.OperationsRequestBuilder.operation(long operationId)`. The method submitted an HTTP request to Horizon with the following path, /operation/<id> , but the correct path is /operations/<id>
* Rename `org.stellar.sdk.requests.PathsRequestBuilder` to `org.stellar.sdk.requests.StrictReceivePathsRequestBuilder`
* Add `sourceAssets()` to `org.stellar.sdk.requests.StrictReceivePathsRequestBuilder` which allows a list of assets to be provided instead of a source account
* Add `org.stellar.sdk.requests.StrictSendPathsRequestBuilder` which is the request builder for the /paths/strict-send endpoint
* Removed deprecated classes: `org.stellar.sdk.PathPaymentOperation` and `org.stellar.sdk.responses.operations.PathPaymentOperationResponse`
* The `fee_paid` field in the Horizon transaction response will be removed when Horizon 0.25 is released. The `fee_paid` field has been replaced by `max_fee`, which defines the maximum fee the source account is willing to pay, and `fee_charged`, which defines the fee that was actually paid for a transaction. Consequently, `getFeePaid()` has been removed from `org.stellar.sdk.responses.Transaction` and has been replaced with `getMaxFee()` and `getFeeCharged()`.

## 0.10.0

### Deprecations

The following methods are deprecated and will be removed in 0.11.0. Please switch to new methods and classes.

Deprecated | New method/class
-|-
`org.stellar.sdk.PathPaymentOperation`                              | `org.stellar.sdk.PathPaymentStrictReceiveOperation`
`org.stellar.sdk.responses.operations.PathPaymentOperationResponse` | `org.stellar.sdk.responses.operations.PathPaymentStrictReceiveOperationResponse`

### Changes

* Add helper method to generate SEP 10 challenge
* Stellar Protocol 12 compatibility.
* Include `path` property in path payment operation responses.
* Provide `includeTransactions()` method for constructing operations requests which include transaction data in the operations response.
* Provide `includeTransactions()` method for constructing payments requests which include transaction data in the payments response.

## 0.9.0
* Use strings to represent account ids instead of KeyPair instances because account ids will not necessarily be valid
  public keys. If you try to parse an invalid public key into a KeyPair you will encounter an exception. To prevent
  exceptions when parsing horizon responses it is better to represent account ids as strings

## 0.8.0

* Removed deprecated methods and classes listed in the 0.7.0 changelog entry
* Configure network at the transaction and server level rather than using a singleton to determine
  which network to use globally.
* Implement hashCode() and equals() on Stellar classes and XDR generated classes
* Add streaming for account Offers
* Add callback to handle SSE failures


## 0.7.0

### Deprecations

The following methods are deprecated and will be removed in 0.8.0. Please switch to new methods and classes.

Deprecated | New method/class
-|-
`org.stellar.sdk.Server#operationFeeStats` | `org.stellar.sdk.Server#feeStats`
`org.stellar.sdk.requests.OperationFeeStatsRequestBuilder` | `org.stellar.sdk.requests.FeeStatsRequestBuilder`
`org.stellar.sdk.responses.OperationFeeStatsResponse` | `org.stellar.sdk.responses.FeeStatsResponse`
`org.stellar.sdk.responses.operations.CreatePassiveOfferOperationResponse` | `org.stellar.sdk.responses.operations.CreatePassiveSellOfferOperationResponse`
`org.stellar.sdk.responses.operations.ManageOfferOperationResponse` | `org.stellar.sdk.responses.operations.ManageOfferSellOperationResponse`
`org.stellar.sdk.CreatePassiveOfferOperation` | `org.stellar.sdk.CreatePassiveSellOfferOperation`
`org.stellar.sdk.ManageOfferOperation` | `org.stellar.sdk.ManageSellOfferOperation`

### Changes

* Stellar Protocol 11 compatibility (#199).
* Compatibility with Horizon API updates (#205).
* Add Support for `InflationOperation` in `Operation.fromXdr` (#194).
* Fixed exception thrown from `ManageOfferOperation.fromXDR` for some offers (#188).
* Send Horizon client fingerprint (#190).
* `Server` now implements `Closeable` interface (#182).
* Fixed `/order_book` endpoint streaming.

## 0.6.0

* Horizon 0.17.0 features (#180)
* Enable setting custom base fee (#177)

## 0.5.0

* Horizon 0.16.0 features (#172)
* Allow no signatures in Transaction.toEnvelopeXdr (#164)
* Fix dependencies shadowing (#173)

## 0.4.1

* Fixed streaming issues.

## 0.4.0

* **Breaking change** `Transaction.Builder` requires `setTimeout` method to be called.
* Added [Horizon 0.15.0](https://github.com/stellar/go/releases/tag/horizon-v0.15.0) features.
* Improved streaming code and dependencies (thanks @jillesvangurp!).
* SEP-0005 derivation (thanks @westonal!).

## 0.3.2

* Non `ed25519` keys are now supported in all responses (fixes #126):
  * `SetOptionsOperationResponse.getSigner` is deprecated. Please use `SetOptionsOperationResponse.getSignerKey`.
  * `AccountResponse.Signer.getAccountId` is deprecated. Please use `AccountResponse.Signer.getKey`.
* Fixed `PathPaymentOperationResponse.getSourceAsset` method (#125).

## 0.3.1

* Fixed condition check in `TimeBounds` when `maxTime` is equal `0`.

## 0.3.0

* Protocol V10 updates:
    * `BumpSequence` operation support ([CAP-0001](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0001.md),
    * Asset liabilities ([CAP-0003](https://github.com/stellar/stellar-protocol/blob/master/core/cap-0003.md),
    * New Horizon fields and effects.
    * Updated XDR classes.
* `Transaction` now has methods to create it from previously built `TransactionEnvelope`.
* Improved `Server.submitTransaction` method, now throws exception for timeouts.

## 0.2.2

* Fixed `MemoReturnHash#toXdr()` method.
* Patch for Horizon [Timeout](https://developers.stellar.org/api/errors/http-status-codes/horizon-specific/timeout/) responses (`SubmitTransactionResponse.getEnvelopeXdr()` and `SubmitTransactionResponse.getResultXdr()`).

## 0.2.1

* Full compatibility with Horizon 0.13.0 [API](https://github.com/stellar/go/blob/master/protocols/horizon/README.md).
* Fixed `Page.getNextPage` #66.

## 0.2.0

* Java SDK now works in Android!
* `Price` constructor is now public.
* Added support for new endpoints and fields added in Horizon v0.12.0.

## 0.1.14

* Fixed `pad()` method in `XdrInputStream`.
* Added utf8 string support for `XdrDataInputStream` and `XdrDataOutputStream`.
* Fixed `AllowTrustOperation.Builder` for `ASSET_TYPE_CREDIT_ALPHANUM12` assets.

## 0.1.13

* `KeyPair.sign` now throws `RuntimeException` when `KeyPair` object does not contain a secret key.
* `SubmitTransactionResponse.getOfferIdFromResult` if offer was taken and `tx_result` does not contain offer ID.

## 0.1.12

- Regenerated XDR classes:
  - `XdrDataOutputStream` class is now padding opaque data.
  - `XdrDataInputStream` class is now throwing an IOException when padding
  bytes are not zeros.
  - Made methods that shouldn't be used outside of `XdrDataOutputStream`
  and `XdrDataInputStream` classes private.
  - Removed unused imports and variables.

## 0.1.11

* Added ability to set TimeBounds using Transaction.Builder
* Implemented `/order_book` and `/order_book/trades` requests.

## 0.1.10

* Fixed a bug in `AssetDeserializer`.
* Fixed a bug in `TransactionResponse`.

## 0.1.9

* Support for new signer types: `sha256Hash`, `preAuthTx`.
* **Breaking change** `Network` must be explicitly selected. Previously testnet was a default network.

## 0.1.8

* New location of `stellar.toml` file

## 0.1.7

* Support for `ManageData` operation ([c5faa15](https://github.com/stellar/java-stellar-sdk/commit/c5faa1578defb6f74513f8f96521c64dbfa6f6f2)),
* `AccountFlag` enum ([4b67e2d](https://github.com/stellar/java-stellar-sdk/commit/4b67e2dd6492c14f833d10532de211382dc04efc)).

## 0.1.6

* Fixed a bug in `OffersRequestBuilder.execute(URI uri)` 
([799f0df](https://github.com/stellar/java-stellar-sdk/commit/799f0dfc7496849e3426706cfc2163379be80918)).

## 0.1.5

* Offers for Accounts ([d5225bc](https://github.com/stellar/java-stellar-sdk/commit/d5225bc4f8613bf1f1fd2a45893f0b5ca4933e76)),
* Add Helper methods for `SubmitTransactionResponse` ([6d14284](https://github.com/stellar/java-stellar-sdk/commit/6d14284fb69f834d6ef1fe3205b267ed63a0eeb4)).

## 0.1.4

* Update and fix XDR ([0b404d9](https://github.com/stellar/java-stellar-sdk/commit/0b404d9)).

## 0.1.3

* Added ResultCodes to SubmitTransactionResponse ([79e2260](https://github.com/stellar/java-stellar-sdk/commit/79e2260)).

## 0.1.2

* Rate limiting data in responses ([e0ee7f1](https://github.com/stellar/java-stellar-sdk/commit/e0ee7f15e3b21fe156e89991629d019c511c4676)).
* Fixed a bug in `Transaction.Builder.build()` ([657c720](https://github.com/stellar/java-stellar-sdk/commit/657c720)).

## 0.1.1

* `Transaction.Builder.addOperation` is now thread safe ([248a4a1](https://github.com/stellar/java-stellar-sdk/commit/248a4a16eab6e0a3d22416a003ab79e077dcc9ba)).
* Added `hashCode` method for `Asset` classes ([ab822e5](https://github.com/stellar/java-stellar-sdk/commit/ab822e563df1e955ca3d9a6af923128eb2ba0de6)).
* `FederationResponse` constructor is now public. ([c4c5a4d](https://github.com/stellar/java-stellar-sdk/commit/c4c5a4de6167bdcc1ce2a3e0f5e3acf5df06eed4)).
* Updates to javadoc.

## 0.1.0

* **Breaking change** Merged [java-stellar-base](https://github.com/stellar/java-stellar-base) and [java-stellar-sdk](https://github.com/stellar/java-stellar-sdk). More info in [#19](https://github.com/stellar/java-stellar-sdk/pull/19).
