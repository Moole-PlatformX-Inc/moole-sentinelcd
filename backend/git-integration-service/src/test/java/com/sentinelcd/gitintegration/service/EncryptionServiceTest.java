package com.sentinelcd.gitintegration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sentinelcd.common.api.exception.PlatformException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EncryptionServiceTest {

  @Test
  @DisplayName("Should successfully encrypt and decrypt a string")
  void shouldEncryptAndDecryptSuccessfully() {
    EncryptionService service = new EncryptionService("ThisIsA32ByteLongSecretKeyForAES");
    String plainText = "my-secret-token";

    String encrypted = service.encrypt(plainText);
    assertNotEquals(plainText, encrypted);

    String decrypted = service.decrypt(encrypted);
    assertEquals(plainText, decrypted);
  }

  @Test
  @DisplayName("Should returning null or empty when encrypting null or empty")
  void shouldReturnNullWhenEncryptingNull() {
    EncryptionService service = new EncryptionService("ThisIsA32ByteLongSecretKeyForAES");
    assertNull(service.encrypt(null));
    assertEquals("", service.encrypt(""));
    assertEquals("   ", service.encrypt("   "));
  }

  @Test
  @DisplayName("Should returning null or empty when decrypting null or empty")
  void shouldReturnNullWhenDecryptingNull() {
    EncryptionService service = new EncryptionService("ThisIsA32ByteLongSecretKeyForAES");
    assertNull(service.decrypt(null));
    assertEquals("", service.decrypt(""));
    assertEquals("   ", service.decrypt("   "));
  }

  @Test
  @DisplayName("Should throw PlatformException when decryption fails with invalid data")
  void shouldThrowWhenDecryptingInvalidData() {
    EncryptionService service = new EncryptionService("ThisIsA32ByteLongSecretKeyForAES");
    assertThrows(PlatformException.class, () -> service.decrypt("invalid-base64-not-encrypted"));
  }

  @Test
  @DisplayName("Should throw IllegalStateException when key is too short")
  void shouldThrowWhenKeyIsTooShort() {
    assertThrows(IllegalStateException.class, () -> new EncryptionService("short"));
    assertThrows(IllegalStateException.class, () -> new EncryptionService(null));
  }
}
