package org.stellar.sdk;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import lombok.NonNull;
import lombok.Value;
import org.stellar.sdk.xdr.Int32;

/** Represents Price. Price in Stellar is represented as a fraction. */
@Value
public class Price {
  /**
   * The numerator of the price fraction.
   *
   * @return the numerator
   */
  int numerator;

  /**
   * The denominator of the price fraction.
   *
   * @return the denominator
   */
  int denominator;

  /**
   * Creates a price from a fraction.
   *
   * @param numerator the numerator of the price fraction, must be greater than 0
   * @param denominator the denominator of the price fraction, must be greater than 0
   * @throws IllegalArgumentException if the numerator or the denominator is not greater than 0
   */
  public Price(int numerator, int denominator) {
    if (numerator <= 0 || denominator <= 0) {
      throw new IllegalArgumentException(
          "Invalid price "
              + numerator
              + "/"
              + denominator
              + ", the numerator and denominator must be greater than 0");
    }
    this.numerator = numerator;
    this.denominator = denominator;
  }

  /**
   * Approximates <code>price</code> to a fraction. Please remember that this function can give
   * unexpected results for values that cannot be represented as a fraction with 32-bit numerator
   * and denominator. It's safer to create a Price object using the constructor.
   *
   * @param price Ex. "1.25"
   * @return a new {@link Price} instance
   * @throws IllegalArgumentException if the price is not a number between 1/2147483647 and
   *     2147483647, the range of a fraction with 32-bit numerator and denominator
   */
  public static Price fromString(@NonNull String price) {
    BigDecimal maxInt = new BigDecimal(Integer.MAX_VALUE);
    BigDecimal number = new BigDecimal(price);
    if (number.compareTo(maxInt) > 0 || number.multiply(maxInt).compareTo(BigDecimal.ONE) < 0) {
      throw new IllegalArgumentException(
          "Invalid price " + price + ", it must be between 1/2147483647 and 2147483647");
    }
    BigDecimal a;
    BigDecimal f;
    List<BigDecimal[]> fractions = new ArrayList<BigDecimal[]>();
    fractions.add(new BigDecimal[] {new BigDecimal(0), new BigDecimal(1)});
    fractions.add(new BigDecimal[] {new BigDecimal(1), new BigDecimal(0)});
    int i = 2;
    while (true) {
      if (number.compareTo(maxInt) > 0) {
        break;
      }
      a = number.setScale(0, RoundingMode.FLOOR);
      f = number.subtract(a);
      BigDecimal h = a.multiply(fractions.get(i - 1)[0]).add(fractions.get(i - 2)[0]);
      BigDecimal k = a.multiply(fractions.get(i - 1)[1]).add(fractions.get(i - 2)[1]);
      if (h.compareTo(maxInt) > 0 || k.compareTo(maxInt) > 0) {
        break;
      }
      fractions.add(new BigDecimal[] {h, k});
      if (f.compareTo(BigDecimal.ZERO) == 0) {
        break;
      }
      number = new BigDecimal(1).divide(f, 20, RoundingMode.HALF_UP);
      i = i + 1;
    }
    BigDecimal n = fractions.get(fractions.size() - 1)[0];
    BigDecimal d = fractions.get(fractions.size() - 1)[1];
    return new Price(n.intValue(), d.intValue());
  }

  /**
   * Generates a Price SDK object from the XDR representation.
   *
   * @param price the XDR Price object
   * @return a new {@link Price} instance
   * @throws IllegalArgumentException if the numerator or the denominator is not greater than 0
   */
  public static Price fromXdr(org.stellar.sdk.xdr.Price price) {
    return new Price(price.getN().getInt32(), price.getD().getInt32());
  }

  /**
   * Generates Price XDR object.
   *
   * @return the XDR representation of this Price
   */
  public org.stellar.sdk.xdr.Price toXdr() {
    org.stellar.sdk.xdr.Price xdr = new org.stellar.sdk.xdr.Price();
    Int32 n = new Int32();
    Int32 d = new Int32();
    n.setInt32(this.numerator);
    d.setInt32(this.denominator);
    xdr.setN(n);
    xdr.setD(d);
    return xdr;
  }

  /**
   * Returns price as a decimal string, without scientific notation.
   *
   * @return the string representation of this Price
   */
  @Override
  public String toString() {
    MathContext mc = MathContext.DECIMAL64;
    BigDecimal result = new BigDecimal(this.numerator).divide(new BigDecimal(this.denominator), mc);
    return result.toPlainString();
  }
}
