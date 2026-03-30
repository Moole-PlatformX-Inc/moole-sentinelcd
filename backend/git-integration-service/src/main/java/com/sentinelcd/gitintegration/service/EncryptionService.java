package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class EncryptionService {

  private static final String ALGORITHM = "AES/GCM/NoPadding";
  private static final int GCM_IV_LENGTH = 12;
  private static final int GCM_TAG_LENGTH = 128;

  private final SecretKeySpec secretKeySpec;

  public EncryptionService(@Value("${app.encryption.key}") String encryptionKey) {
    if (encryptionKey == null || encryptionKey.length() < 32) {
      throw new IllegalStateException("Encryption key must be at least 32 characters long");
    }
    byte[] key = encryptionKey.substring(0, 32).getBytes(StandardCharsets.UTF_8);
    this.secretKeySpec = new SecretKeySpec(key, "AES");
  }

  public String encrypt(String plainText) {
    try {
      if (plainText == null || plainText.trim().isEmpty()) {
        return plainText;
      }
      Cipher cipher = Cipher.getInstance(ALGORITHM);
      byte[] iv = new byte[GCM_IV_LENGTH];
      new SecureRandom().nextBytes(iv);
      GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
      cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, parameterSpec);

      byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
      byte[] encrypted = new byte[iv.length + cipherText.length];
      System.arraycopy(iv, 0, encrypted, 0, iv.length);
      System.arraycopy(cipherText, 0, encrypted, iv.length, cipherText.length);

      return Base64.getEncoder().encodeToString(encrypted);
    } catch (Exception e) {
      throw new PlatformException("Encryption failed", HttpStatus.INTERNAL_SERVER_ERROR);
    }
  }

  public String decrypt(String encryptedText) {
    try {
      if (encryptedText == null || encryptedText.trim().isEmpty()) {
        return encryptedText;
      }
      byte[] decoded = Base64.getDecoder().decode(encryptedText);
      Cipher cipher = Cipher.getInstance(ALGORITHM);
      GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, decoded, 0, GCM_IV_LENGTH);
      cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, parameterSpec);

      byte[] plainText = cipher.doFinal(decoded, GCM_IV_LENGTH, decoded.length - GCM_IV_LENGTH);
      return new String(plainText, StandardCharsets.UTF_8);
    } catch (Exception e) {
      throw new PlatformException("Decryption failed", HttpStatus.INTERNAL_SERVER_ERROR);
    }
  }
}
