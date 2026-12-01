package org.stellar.javastellarsdkdemoapp

import android.os.Build
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.stellar.sdk.Account
import org.stellar.sdk.Address
import org.stellar.sdk.Auth
import org.stellar.sdk.Base64Factory
import org.stellar.sdk.FeeBumpTransaction
import org.stellar.sdk.KeyPair
import org.stellar.sdk.Network
import org.stellar.sdk.Server
import org.stellar.sdk.SorobanServer
import org.stellar.sdk.StrKey
import org.stellar.sdk.TimeBounds
import org.stellar.sdk.Transaction
import org.stellar.sdk.TransactionBuilder
import org.stellar.sdk.TransactionPreconditions
import org.stellar.sdk.exception.NetworkException
import org.stellar.sdk.federation.Federation
import org.stellar.sdk.operations.InvokeHostFunctionOperation
import org.stellar.sdk.scval.Scv
import org.stellar.sdk.xdr.ContractExecutable
import org.stellar.sdk.xdr.ContractExecutableType
import org.stellar.sdk.xdr.ContractIDPreimage
import org.stellar.sdk.xdr.ContractIDPreimage.ContractIDPreimageFromAddress
import org.stellar.sdk.xdr.ContractIDPreimageType
import org.stellar.sdk.xdr.CreateContractArgs
import org.stellar.sdk.xdr.HostFunction
import org.stellar.sdk.xdr.HostFunctionType
import org.stellar.sdk.xdr.Int64
import org.stellar.sdk.xdr.InvokeContractArgs
import org.stellar.sdk.xdr.LedgerEntryType
import org.stellar.sdk.xdr.LedgerFootprint
import org.stellar.sdk.xdr.LedgerKey
import org.stellar.sdk.xdr.LedgerKey.LedgerKeyAccount
import org.stellar.sdk.xdr.SCValType
import org.stellar.sdk.xdr.SorobanAddressCredentials
import org.stellar.sdk.xdr.SorobanAuthorizationEntry
import org.stellar.sdk.xdr.SorobanAuthorizedFunction
import org.stellar.sdk.xdr.SorobanAuthorizedFunctionType
import org.stellar.sdk.xdr.SorobanAuthorizedInvocation
import org.stellar.sdk.xdr.SorobanCredentials
import org.stellar.sdk.xdr.SorobanCredentialsType
import org.stellar.sdk.xdr.SorobanResources
import org.stellar.sdk.xdr.SorobanTransactionData
import org.stellar.sdk.xdr.Uint256
import org.stellar.sdk.xdr.Uint32
import org.stellar.sdk.xdr.XdrUnsignedInteger

private const val TAG = "MainInstrumentedTest"

@RunWith(AndroidJUnit4::class)
class MainInstrumentedTest {

    @Test
    fun testAndroidSpiAndKeyPair() {
        val base64 = Base64Factory.getInstance()
        assertTrue(
            "Expected AndroidSdkProvider.AndroidBase64 via ServiceLoader, got ${base64::class.java.name}",
            base64 is AndroidSdkProvider.AndroidBase64
        )

        val raw = "stellar-android-spi".toByteArray(Charsets.UTF_8)
        val encoded = base64.encodeToString(raw)
        assertArrayEquals(raw, base64.decode(encoded))

        // Exercises Base32 SPI (StrKey) and BouncyCastle Ed25519 signing/verifying on ART
        val source = KeyPair.fromSecretSeed(
            "SCH27VUZZ6UAKB67BDNF6FA42YMBMQCBKXWGMFD5TZ6S5ZZCZFLRXKHS"
        )
        assertTrue(StrKey.isValidEd25519PublicKey(source.accountId))

        val randomPair = KeyPair.random()
        assertTrue(StrKey.isValidEd25519PublicKey(randomPair.accountId))
        val signature = randomPair.sign(raw)
        assertTrue(randomPair.verify(raw, signature))
    }

    @Test
    fun testBuildSignAndParseSorobanTransaction() {
        val source = KeyPair.fromSecretSeed(
            "SCH27VUZZ6UAKB67BDNF6FA42YMBMQCBKXWGMFD5TZ6S5ZZCZFLRXKHS"
        )

        val ledgerKey = LedgerKey.builder()
            .discriminant(LedgerEntryType.ACCOUNT)
            .account(
                LedgerKeyAccount.builder()
                    .accountID(
                        KeyPair.fromAccountId(
                            "GB7TAYRUZGE6TVT7NHP5SMIZRNQA6PLM423EYISAOAP3MKYIQMVYP2JO"
                        ).xdrAccountId
                    )
                    .build()
            )
            .build()
        val sorobanData = SorobanTransactionData.builder()
            .resources(
                SorobanResources.builder()
                    .footprint(
                        LedgerFootprint.builder()
                            .readOnly(arrayOf(ledgerKey))
                            .readWrite(arrayOf())
                            .build()
                    )
                    .diskReadBytes(Uint32(XdrUnsignedInteger(699)))
                    .writeBytes(Uint32(XdrUnsignedInteger(0)))
                    .instructions(Uint32(XdrUnsignedInteger(34567)))
                    .build()
            )
            .resourceFee(Int64(100L))
            .ext(
                SorobanTransactionData.SorobanTransactionDataExt.builder()
                    .discriminant(0)
                    .build()
            )
            .build()
        val sorobanDataString = sorobanData.toXdrBase64()

        val createContractArgs = CreateContractArgs.builder()
            .contractIDPreimage(
                ContractIDPreimage.builder()
                    .discriminant(ContractIDPreimageType.CONTRACT_ID_PREIMAGE_FROM_ADDRESS)
                    .fromAddress(
                        ContractIDPreimageFromAddress.builder()
                            .address(
                                Address(
                                    "GB7TAYRUZGE6TVT7NHP5SMIZRNQA6PLM423EYISAOAP3MKYIQMVYP2JO"
                                ).toSCAddress()
                            )
                            .salt(Uint256(ByteArray(32)))
                            .build()
                    )
                    .build()
            )
            .executable(
                ContractExecutable.builder()
                    .discriminant(ContractExecutableType.CONTRACT_EXECUTABLE_STELLAR_ASSET)
                    .build()
            )
            .build()
        val hostFunction = HostFunction.builder()
            .discriminant(HostFunctionType.HOST_FUNCTION_TYPE_CREATE_CONTRACT)
            .createContract(createContractArgs)
            .build()
        val invokeHostFunctionOperation =
            InvokeHostFunctionOperation.builder().hostFunction(hostFunction).build()

        val sequenceNumber = 2908908335136768L
        val account = Account(source.accountId, sequenceNumber)
        val transaction = TransactionBuilder(account, Network.TESTNET)
            .addOperation(invokeHostFunctionOperation)
            .addPreconditions(
                TransactionPreconditions.builder().timeBounds(TimeBounds(0, 0)).build()
            )
            .setBaseFee(100)
            .setSorobanData(sorobanDataString)
            .build()
        transaction.sign(source)

        val envelopeXdr = transaction.toEnvelopeXdrBase64()
        val parsed = Transaction.fromEnvelopeXdr(envelopeXdr, Network.TESTNET)
        assertTrue(parsed is Transaction)
        assertEquals(transaction.hashHex(), parsed.hashHex())
        assertEquals(1, parsed.signatures.size)
    }

    @Test
    fun testAuthorizeSorobanEntry() {
        val contractId = "CDCYWK73YTYFJZZSJ5V7EDFNHYBG4QN3VUNG2IGD27KJDDPNCZKBCBXK"
        val signer = KeyPair.fromSecretSeed(
            "SAEZSI6DY7AXJFIYA4PM6SIBNEYYXIEM2MSOTHFGKHDW32MBQ7KVO6EN"
        )
        val validUntilLedgerSeq = 654656L
        val network = Network.TESTNET

        val credentials = SorobanCredentials.builder()
            .discriminant(SorobanCredentialsType.SOROBAN_CREDENTIALS_ADDRESS)
            .address(
                SorobanAddressCredentials.builder()
                    .address(Address(signer.accountId).toSCAddress())
                    .nonce(Int64(123456789L))
                    .signatureExpirationLedger(Uint32(XdrUnsignedInteger(0L)))
                    .signature(Scv.toVoid())
                    .build()
            )
            .build()
        val invocation = SorobanAuthorizedInvocation.builder()
            .function(
                SorobanAuthorizedFunction.builder()
                    .discriminant(
                        SorobanAuthorizedFunctionType.SOROBAN_AUTHORIZED_FUNCTION_TYPE_CONTRACT_FN
                    )
                    .contractFn(
                        InvokeContractArgs.builder()
                            .contractAddress(Address(contractId).toSCAddress())
                            .functionName(Scv.toSymbol("increment").sym)
                            .args(arrayOfNulls(0))
                            .build()
                    )
                    .build()
            )
            .subInvocations(arrayOfNulls(0))
            .build()
        val entry = SorobanAuthorizationEntry.builder()
            .credentials(credentials)
            .rootInvocation(invocation)
            .build()

        val signedEntry = Auth.authorizeEntry(
            entry.toXdrBase64(),
            signer,
            validUntilLedgerSeq,
            network
        )
        assertEquals(
            validUntilLedgerSeq,
            signedEntry.credentials.address.signatureExpirationLedger.uint32.number.toLong()
        )
        assertNotEquals(
            SCValType.SCV_VOID,
            signedEntry.credentials.address.signature.discriminant
        )
        assertFalse(signedEntry.toXdrBase64().isNullOrEmpty())
    }

    @Test
    fun testHorizonQueriesAndSubmitTransaction() {
        // Not enabled if Android SDK version is less than 26,
        // see https://stackoverflow.com/questions/64844311/certpathvalidatorexception-connecting-to-a-lets-encrypt-host-on-android-m-or-ea
        assumeTrue("Requires API >= 26 for Let's Encrypt root certificate", Build.VERSION.SDK_INT >= 26)

        Server("https://horizon.stellar.org").use { server ->
            val horizonResp = retryOnNetworkFailure {
                server.root().execute()
            }
            assertNotNull(horizonResp)
            assertEquals(Network.PUBLIC.networkPassphrase, horizonResp.networkPassphrase)

            val txResp = retryOnNetworkFailure {
                val xdr = server.transactions()
                    .limit(1)
                    .includeFailed(false)
                    .execute()
                    .records[0]
                    .envelopeXdr
                when (val tx = Transaction.fromEnvelopeXdr(xdr, Network.PUBLIC)) {
                    is Transaction -> server.submitTransaction(tx, true)
                    is FeeBumpTransaction -> server.submitTransaction(tx, true)
                    else -> throw AssertionError("Unexpected transaction type: ${tx::class.java.name}")
                }
            }
            Log.d(TAG, "Horizon submitTransaction resp: $txResp")
            assertNotNull(txResp)
            assertFalse(txResp.hash.isNullOrEmpty())
        }
    }

    @Test
    fun testSorobanRpcGetNetwork() {
        assumeTrue("Requires API >= 26 for Let's Encrypt root certificate", Build.VERSION.SDK_INT >= 26)

        SorobanServer("https://soroban-testnet.stellar.org:443").use { sorobanServer ->
            val networkResp = retryOnNetworkFailure {
                sorobanServer.network
            }
            assertEquals(Network.TESTNET.networkPassphrase, networkResp.passphrase)
        }
    }

    @Test
    fun testFederationResolveAddress() {
        assumeTrue("Requires API >= 26 for Let's Encrypt root certificate", Build.VERSION.SDK_INT >= 26)

        val fedResp = retryOnNetworkFailure {
            Federation().resolveAddress("example*lobstr.co")
        }
        assertNotNull(fedResp)
        assertNotNull(fedResp.accountId)
        assertTrue(StrKey.isValidEd25519PublicKey(fedResp.accountId))
    }

    private fun <T> retryOnNetworkFailure(
        maxAttempts: Int = 3,
        delayMillis: Long = 2_000L,
        block: () -> T
    ): T {
        var lastError: Throwable? = null
        for (attempt in 1..maxAttempts) {
            try {
                return block()
            } catch (e: NetworkException) {
                lastError = e
                Log.w(TAG, "Transient network error on attempt $attempt/$maxAttempts", e)
            } catch (e: IOException) {
                lastError = e
                Log.w(TAG, "Transient I/O error on attempt $attempt/$maxAttempts", e)
            }
            if (attempt < maxAttempts) {
                Thread.sleep(delayMillis)
            }
        }
        throw lastError!!
    }
}
