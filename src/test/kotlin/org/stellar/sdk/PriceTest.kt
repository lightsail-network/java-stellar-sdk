package org.stellar.sdk

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withTests
import io.kotest.matchers.shouldBe
import org.stellar.sdk.xdr.Int32

data class PriceTestCase(
  val input: String,
  val expectedNumerator: Int,
  val expectedDenominator: Int,
)

class PriceTest :
  FunSpec({
    context("Price.fromString()") {
      withTests(
        nameFn = {
          "should parse '${it.input}' to ${it.expectedNumerator}/${it.expectedDenominator}"
        },
        PriceTestCase("0.1", 1, 10),
        PriceTestCase("0.01", 1, 100),
        PriceTestCase("0.001", 1, 1000),
        PriceTestCase("543.01793", 54301793, 100000),
        PriceTestCase("319.69983", 31969983, 100000),
        PriceTestCase("0.93", 93, 100),
        PriceTestCase("0.5", 1, 2),
        PriceTestCase("1.730", 173, 100),
        PriceTestCase("0.85334384", 5333399, 6250000),
        PriceTestCase("5.5", 11, 2),
        PriceTestCase("2.72783", 272783, 100000),
        PriceTestCase("638082.0", 638082, 1),
        PriceTestCase("2.93850088", 36731261, 12500000),
        PriceTestCase("58.04", 1451, 25),
        PriceTestCase("41.265", 8253, 200),
        PriceTestCase("5.1476", 12869, 2500),
        PriceTestCase("95.14", 4757, 50),
        PriceTestCase("0.74580", 3729, 5000),
        PriceTestCase("4119.0", 4119, 1),
        PriceTestCase("1073742464.5", 1073742464, 1),
        PriceTestCase("1635962526.2", 1635962526, 1),
        PriceTestCase("2147483647", 2147483647, 1),
        // The smallest price, as toString() writes it.
        PriceTestCase("0.0000000004656612875245797", 1, 2147483647),
      ) { testCase ->
        val price = Price.fromString(testCase.input)
        price.numerator shouldBe testCase.expectedNumerator
        price.denominator shouldBe testCase.expectedDenominator
        Price.fromXdr(price.toXdr()) shouldBe price
      }

      withTests(
        nameFn = { "should reject '$it'" },
        "0",
        "0.0",
        "-1",
        "-0.5",
        "-4294967295", // 1 when truncated to 32 bits
        "2147483647.5",
        "2147483648",
        "1e100000000",
        "0.0000000004656612875245796",
        "0.000000000001",
        "1e-100000000",
      ) { price ->
        shouldThrow<IllegalArgumentException> { Price.fromString(price) }.message shouldBe
          "Invalid price $price, it must be between 1/2147483647 and 2147483647"
      }
    }

    test("Price.fromXdr() should reject an invalid price") {
      shouldThrow<IllegalArgumentException> {
        Price.fromXdr(org.stellar.sdk.xdr.Price(Int32(1), Int32(0)))
      }
    }

    context("Price constructor") {
      test("should create price with numerator and denominator") {
        val price = Price(3, 4)
        price.numerator shouldBe 3
        price.denominator shouldBe 4
      }

      withTests(
        nameFn = { "should reject ${it.first}/${it.second}" },
        0 to 1,
        1 to 0,
        -1 to 1,
        1 to -1,
        -1 to -1,
      ) { (numerator, denominator) ->
        shouldThrow<IllegalArgumentException> { Price(numerator, denominator) }.message shouldBe
          "Invalid price $numerator/$denominator, the numerator and denominator must be greater than 0"
      }
    }

    context("Price.toString()") {
      test("should return decimal representation") {
        Price(1, 2).toString() shouldBe "0.5"
        Price(3, 4).toString() shouldBe "0.75"
        Price(5, 1).toString() shouldBe "5"
        Price(2147483647, 1).toString() shouldBe "2147483647"
      }

      test("should not use scientific notation") {
        Price(1, 10000000).toString() shouldBe "0.0000001"
        Price(1, 2147483647).toString() shouldBe "0.0000000004656612875245797"
      }
    }
  })
