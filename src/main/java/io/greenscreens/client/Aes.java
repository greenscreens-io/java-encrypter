/*
 * Copyright (C) 2015 - 2027 Green Screens Ltd.
 */
package io.greenscreens.client;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.spec.AlgorithmParameterSpec;
import java.util.Arrays;
import java.util.Objects;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * AES encryption class
 */
final class Aes {

	private static Logger LOG = LoggerFactory.getLogger(Aes.class);

	private static final Charset ASCII = StandardCharsets.US_ASCII;
	private static final Charset UTF8 = StandardCharsets.UTF_8;
	
	private static final String AES_GCM = "AES/GCM/NoPadding";
	private static final String AES_CTR = "AES/CTR/NoPadding";

	/**
	 * Use SunJCE as it might support hardware AES-NI.
	 * BouncyCastle does not support it. - ~250.000 calc/sec
	 * Hardware AES-NI is about 10x faster - ~2 million calc/sec
	 */
	private static final String PROVIDER = "SunJCE";
	
	private static Cipher cipher;
	
	private AlgorithmParameterSpec ivspec;
	private SecretKey keyspec;
	private int size;

	public static AlgorithmParameterSpec toVector(final byte[] iv, final AlgorithmParameterSpec def) {
		return Objects.isNull(iv) ? def : ( iv.length == 12 ? new GCMParameterSpec(128, iv) : new IvParameterSpec(iv));
	}
	
	/**
	 * AES instance factory
	 * @return
	 * @throws IOException 
	 */
	public static Aes get() throws IOException {
		final Aes crypt = new Aes();
		return crypt;
	}

	/**
	 * AES constructor
	 * @throws IOException 
	 */
	public Aes() throws IOException {
		super();		
		final byte[] k = SecurityProvider.getRandomString(16);
		final byte[] i = SecurityProvider.getRandomString(16);
		init(k, i);
	}


	public Aes(final byte[] secretKey) throws IOException {
		Objects.requireNonNull(secretKey, "Parameter undefined");
		final int len = secretKey.length;
		if (!(len == 16 || len == 32 || len == 28)) {
			throw new IOException("Invalid AES key length");
		}
		if (len == 32) {
			init(Arrays.copyOfRange(secretKey, 0, 16), Arrays.copyOfRange(secretKey, 16, 32));
		} else if (len == 28) {
			init(Arrays.copyOfRange(secretKey, 0, 16), Arrays.copyOfRange(secretKey, 16, 12));
		} else {
			init(secretKey, secretKey);
		}
	}

	public Aes(final SecretKey keyspec, final AlgorithmParameterSpec ivspec) throws IOException {
		super();
		this.keyspec = keyspec;
		this.ivspec = ivspec;
		initSize(AES_GCM);
	}

	public Aes(final SecretKey keyspec) throws IOException {
		super();
		this.keyspec = keyspec;
		initSize(AES_GCM);
	}

	public Aes(final byte[] secretKey, final byte[] vector) throws IOException {
		setSecretKey(secretKey);
		setIv(vector);
		initSize(vector.length == 12 ? AES_GCM : AES_CTR);
	}


	void init(final String secretKey, final String vector) throws IOException {
		setSecretKey(secretKey);
		setIv(vector);
		initSize(vector.length() == 12 ? AES_GCM : AES_CTR);
	}

	void init(final byte[] secretKey, final byte[] vector) throws IOException {
		setSecretKey(secretKey);
		setIv(vector);
		initSize(vector.length == 12 ? AES_GCM : AES_CTR);
	}

	private void initSize(final String transformation) throws IOException {
		try {
			cipher = Cipher.getInstance(transformation, PROVIDER);
			size = cipher.getBlockSize();
		} catch (final Exception e) {
			final String msg = Utils.toMessage(e);
			LOG.error(msg);
			LOG.debug(msg, e);
			throw new IOException(e);
		}
	}

	public void setSecretKey(final String secretKey) throws IOException {
		final int len = Utils.length(secretKey);
		if (!(len == 16 || len == 32)) {
			throw new IOException("Invalid AES key length");
		}
		keyspec = new SecretKeySpec(secretKey.getBytes(ASCII), "AES");
	}
	
	public void setSecretKey(final byte[] secretKey) throws IOException {
		Objects.requireNonNull(secretKey, "Parameter undefined");
		final int len = secretKey.length;
		if (!(len == 16 || len == 32)) {
			throw new IOException("Invalid AES key length");
		}
		keyspec = new SecretKeySpec(secretKey, "AES");
	}
	
	public void setIv(final String iv) {
		setIv(iv.getBytes(ASCII));
	}
	
	public void setIv(final byte[] iv) {
		ivspec = toVector(iv, null);
	}
	
	public byte[] getIV() {
		if (ivspec instanceof GCMParameterSpec) {
			return ((GCMParameterSpec) ivspec).getIV();
		}
		return ((IvParameterSpec) ivspec).getIV();
	}
	
	public byte[] encoded() {
		return ByteBuffer.allocate(vectorSize() + keyspec.getEncoded().length)
		.put(getIV())
		.put(keyspec.getEncoded())
		.array();
	}
	
	/**
	 * Encrypt text with provided initialization vector 
	 * @param text
	 * @param iv
	 * @return
	 * @throws Exception
	 */
	private byte[] encryptData(final String text, final AlgorithmParameterSpec iv) throws Exception {

		if (Objects.isNull(text) || text.length() == 0) {
			throw new Exception("Empty string");
		}

		byte[] encrypted = null;

		try {
			cipher.init(Cipher.ENCRYPT_MODE, keyspec, iv);
			encrypted = cipher.doFinal(Utils.padString(text).getBytes(UTF8));
		} catch (Exception e) {
			LOG.error(e.getMessage());
			throw e;
		}

		return encrypted;
	}

	/**
	 * Encrypts string to hex string
	 */
	public String encrypt(final String text) throws Exception {
		return Utils.bytesToHex(encryptData(text, ivspec));
	}


	boolean isGCM() {
		return AES_GCM.equalsIgnoreCase(cipher.getAlgorithm());
	}

	public int vectorSize() {
		return isGCM() ? 12 : 16;
	}

	public int tagSize() {
		return isGCM() ? 16 : 0;
	}

	public Cipher getCipher() {
		return cipher;
	}	
	
	public boolean isValid() {
		return size > 0 && keyspec != null && ivspec != null;
	}

}
