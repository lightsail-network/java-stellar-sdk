package org.stellar.sdk;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Optional;
import org.stellar.sdk.exception.UnexpectedException;

/**
 * Utility class for common operations.
 *
 * <p>note: For some reason we need to make it public, but I don't recommend to use it directly.
 */
public class Util {
  /**
   * Returns hex representation of <code>bytes</code> array.
   *
   * @param bytes byte array to convert to hex
   * @return hex representation of the byte array (uppercase)
   */
  public static String bytesToHex(byte[] bytes) {
    char[] hexChars = new char[bytes.length * 2];
    for (int i = 0; i < bytes.length; i++) {
      int v = bytes[i] & 0xFF;
      hexChars[i * 2] = HEX_DIGITS[v >>> 4];
      hexChars[i * 2 + 1] = HEX_DIGITS[v & 0x0F];
    }
    return new String(hexChars);
  }

  /**
   * Returns byte array representation of <code>hex</code> string.
   *
   * @param s hex string to convert to byte array
   * @return byte array representation of the hex string
   * @throws IllegalArgumentException if the string contains non-hex characters or has odd length
   */
  public static byte[] hexToBytes(String s) {
    int len = s.length();
    if (len % 2 != 0) {
      throw new IllegalArgumentException("Invalid hex string, the length must be even, got " + len);
    }
    byte[] bytes = new byte[len / 2];
    for (int i = 0; i < len; i += 2) {
      int high = Character.digit(s.charAt(i), 16);
      int low = Character.digit(s.charAt(i + 1), 16);
      if (high == -1 || low == -1) {
        throw new IllegalArgumentException("Invalid hex string, it contains a non-hex character");
      }
      bytes[i / 2] = (byte) ((high << 4) | low);
    }
    return bytes;
  }

  private static final char[] HEX_DIGITS = "0123456789ABCDEF".toCharArray();

  /**
   * Returns SHA-256 hash of <code>data</code>.
   *
   * @param data byte array to hash
   * @return SHA-256 hash of the data
   */
  public static byte[] hash(byte[] data) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      md.update(data);
      return md.digest();
    } catch (NoSuchAlgorithmException e) {
      throw new UnexpectedException("SHA-256 not implemented");
    }
  }

  /**
   * Pads <code>bytes</code> array to <code>length</code> with zeros.
   *
   * @param bytes byte array to pad
   * @param length length of the resulting array
   * @return padded byte array
   */
  static byte[] paddedByteArray(byte[] bytes, int length) {
    byte[] finalBytes = new byte[length];
    Arrays.fill(finalBytes, (byte) 0);
    System.arraycopy(bytes, 0, finalBytes, 0, bytes.length);
    return finalBytes;
  }

  /**
   * Pads <code>string</code> to <code>length</code> with zeros.
   *
   * @param string string to pad
   * @param length length of the resulting array
   * @return padded byte array
   */
  public static byte[] paddedByteArray(String string, int length) {
    return Util.paddedByteArray(string.getBytes(StandardCharsets.UTF_8), length);
  }

  /**
   * Remove zeros from the end of <code>bytes</code> array.
   *
   * @param bytes byte array to trim
   * @return trimmed byte array
   */
  static String paddedByteArrayToString(byte[] bytes) {
    String[] strArray = new String(bytes, StandardCharsets.UTF_8).split("\0");
    if (strArray.length > 0) {
      return strArray[0];
    }
    return "";
  }

  /**
   * Get the version of the SDK
   *
   * @return version
   */
  public static String getSdkVersion() {
    String clientVersion = "dev";
    String implementationVersion = Util.class.getPackage().getImplementationVersion();
    if (implementationVersion != null) {
      clientVersion = implementationVersion;
    }
    return clientVersion;
  }

  /**
   * Throws {@link IllegalArgumentException} if the given asset is native (XLM).
   *
   * @param asset The asset to check
   * @return the asset cast to {@link AssetTypeCreditAlphaNum}
   */
  public static AssetTypeCreditAlphaNum assertNonNativeAsset(Asset asset) {
    if (asset instanceof AssetTypeCreditAlphaNum) {
      return (AssetTypeCreditAlphaNum) asset;
    }
    throw new IllegalArgumentException("native assets are not supported");
  }

  /**
   * Returns an 8 byte array representation of a BigInteger value.
   *
   * @param value BigInteger value to convert to byte array
   * @return byte array
   */
  public static byte[] getBytes(BigInteger value) {
    byte[] bytes = value.toByteArray();
    if (bytes.length < 8) {
      byte[] temp = new byte[8];
      System.arraycopy(bytes, 0, temp, 8 - bytes.length, bytes.length);
      bytes = temp;
    } else if (bytes.length > 8) {
      bytes = Arrays.copyOfRange(bytes, bytes.length - 8, bytes.length);
    }
    return bytes;
  }

  /**
   * Compares two byte arrays lexicographically, treating each byte as unsigned. This matches the
   * ordering the Soroban host applies to XDR-encoded keys and addresses (e.g. when sorting {@code
   * SCMap} entries or delegate addresses).
   *
   * @param a the first byte array
   * @param b the second byte array
   * @return a negative integer, zero, or a positive integer as {@code a} is less than, equal to, or
   *     greater than {@code b}
   */
  public static int compareBytesUnsigned(byte[] a, byte[] b) {
    int minLength = Math.min(a.length, b.length);
    for (int i = 0; i < minLength; i++) {
      int cmp = Integer.compare(a[i] & 0xff, b[i] & 0xff);
      if (cmp != 0) {
        return cmp;
      }
    }
    return Integer.compare(a.length, b.length);
  }

  /**
   * Decodes {@code bytes} as UTF-8 text, returning empty when they are not valid UTF-8.
   *
   * <p>Unlike {@code new String(bytes, UTF_8)} (and {@link
   * org.stellar.sdk.xdr.XdrString#toString()}), this never substitutes {@code U+FFFD} for malformed
   * input, so distinct byte strings never decode to the same text. Use it for values that are byte
   * strings carrying a hint of text rather than text proper — an {@code SCV_STRING} payload, or a
   * <a href="https://stellar.org/protocol/cap-85" target="_blank">CAP-85</a> executable tag — and
   * show the raw bytes when it returns empty.
   *
   * @param bytes the bytes to decode
   * @return the decoded text, or {@link Optional#empty()} if {@code bytes} are not valid UTF-8
   */
  public static Optional<String> decodeUtf8(byte[] bytes) {
    try {
      return Optional.of(
          StandardCharsets.UTF_8
              .newDecoder()
              .onMalformedInput(CodingErrorAction.REPORT)
              .onUnmappableCharacter(CodingErrorAction.REPORT)
              .decode(ByteBuffer.wrap(bytes))
              .toString());
    } catch (CharacterCodingException e) {
      return Optional.empty();
    }
  }

  /** The function that converts XDR string to XDR object. */
  @FunctionalInterface
  public interface XdrDecodeFunction<T, R> {
    R apply(T t) throws IOException;
  }

  /**
   * Parses XDR string to XDR object.
   *
   * @param xdr XDR string
   * @param fromXdrBase64 function that converts XDR string to XDR object
   * @return XDR object, or null if the input string is null or empty
   * @param <T> type of XDR object
   */
  public static <T> T parseXdr(String xdr, XdrDecodeFunction<String, T> fromXdrBase64) {
    if (xdr == null || xdr.isEmpty()) {
      return null;
    }
    try {
      return fromXdrBase64.apply(xdr);
    } catch (IOException e) {
      throw new UnexpectedException("Unable to parse XDR string", e);
    }
  }
}
