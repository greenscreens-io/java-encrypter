/*
 * Copyright (C) 2015 - 2027 Green Screens Ltd.
 */
package io.greenscreens.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import javax.crypto.KeyAgreement;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.bouncycastle.crypto.digests.SHA384Digest;
import org.bouncycastle.crypto.generators.HKDFBytesGenerator;
import org.bouncycastle.crypto.params.HKDFParameters;
import org.bouncycastle.jce.interfaces.ECPublicKey;
import org.bouncycastle.util.encoders.Hex;

/**
 * Helper to work with encrypted URL for GSv6+.
 * Uses ECDH key exchange.
 */
enum SharedSecret {
;

	private static final String ALGO = "ECDH"; 
	private static final String CIPHER = "P-384"; // "prime256v1";
	private static final String INFO = "quark-security";
	
	static KeyFactory getKeyFactory() throws NoSuchAlgorithmException, NoSuchProviderException{
		return KeyFactory.getInstance(ALGO, SecurityProvider.provider());
	}
	
	static KeyPairGenerator getKeyPairGen() throws InvalidAlgorithmParameterException, NoSuchAlgorithmException, NoSuchProviderException{
		final KeyPairGenerator kpgen = KeyPairGenerator.getInstance(ALGO, SecurityProvider.provider());
		kpgen.initialize(new ECGenParameterSpec(CIPHER), new SecureRandom());
		return kpgen;
	}
	
	/**
	 * Generate a new EC-384 key pair
	 * @return
	 * @throws InvalidAlgorithmParameterException
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchProviderException
	 */
	static KeyPair newKeyPair() throws InvalidAlgorithmParameterException, NoSuchAlgorithmException, NoSuchProviderException {
		return SharedSecret.getKeyPairGen().generateKeyPair();
	}
	
	/**
	 * Generate a shared secret from server public key and a local key-pair
	 * @param privateKey
	 * @param publicKey
	 * @return
	 * @throws NoSuchProviderException 
	 * @throws NoSuchAlgorithmException 
	 * @throws InvalidKeyException 
	 * @throws Exception
	 */
	public static byte[] doKeyExchange(final PrivateKey privateKey, final PublicKey publicKey) throws NoSuchAlgorithmException, NoSuchProviderException, InvalidKeyException   {
		final KeyAgreement ka = KeyAgreement.getInstance(ALGO, SecurityProvider.provider());
		ka.init(privateKey);
		ka.doPhase(publicKey, true);
		return ka.generateSecret();
	}
	

	/**
	 * Decode Base64 encoded PublicKey
	 * @param key
	 * @return
	 * @throws NoSuchAlgorithmException
	 * @throws NoSuchProviderException
	 * @throws InvalidKeySpecException
	 */
	public static PublicKey decode(final String key) throws NoSuchAlgorithmException, NoSuchProviderException, InvalidKeySpecException {
		final byte[] serverKeyBin = Base64.getDecoder().decode(key);
		final X509EncodedKeySpec spec = new X509EncodedKeySpec(serverKeyBin);
		final KeyFactory kf = getKeyFactory();
		return kf.generatePublic(spec);
	}

	/**
	 * Generate AES GCM based on derived shared secret from server public key and client private key
	 * @param publicKey - server public key
	 * @param privateKey - client private key
	 * @param salt - random 48 byte (384 bit)
	 * @param iv	- random 12 byte (96 bit IV for AES GCM)
	 * @return - Shared Aes encryption
	 * @throws NoSuchProviderException 
	 * @throws NoSuchAlgorithmException 
	 * @throws InvalidKeyException 
	 * @throws IOException 
	 * @throws Exception 
	 */
	public static Aes initDerivedKey(final PublicKey publicKey, final PrivateKey privateKey, final byte [] salt, final byte [] iv) throws InvalidKeyException, NoSuchAlgorithmException, NoSuchProviderException, IOException  {
		final byte [] info = INFO.getBytes(StandardCharsets.UTF_8);
		final byte[] shredSecret = SharedSecret.doKeyExchange(privateKey, publicKey);
		final SecretKey aesKey = SharedSecret.generateAESKey(shredSecret, salt, info, 32);
		final Aes aes = new Aes(aesKey);
		aes.setIv(iv);
		return aes;
	}

	/**
	 * Generate AES GCM from raw bytes 
	 * @param sharedSecret - shared secret derived from public / private keys
	 * @param salt - random 384 bit (48) bytes
	 * @param info - random  96 bit (12) bytes
	 * @param keyLengthBytes 
	 * @return
	 */
	public static SecretKey generateAESKey(final byte[] sharedSecret, final byte[] salt, final byte[] info, final int keyLengthBytes) {

	    if (sharedSecret == null || sharedSecret.length == 0) {
	        throw new IllegalArgumentException("Invalid shared secret");
	    }

	    if (keyLengthBytes != 16 &&
	        keyLengthBytes != 24 &&
	        keyLengthBytes != 32) {
	        throw new IllegalArgumentException("Invalid AES key length");
	    }

		final HKDFBytesGenerator hkdfGen = new HKDFBytesGenerator(new SHA384Digest());
		final HKDFParameters params = new HKDFParameters(sharedSecret, salt, info);

		hkdfGen.init(params);

		final byte[] derivedKeyBytes = new byte[keyLengthBytes];
		hkdfGen.generateBytes(derivedKeyBytes, 0, keyLengthBytes);

		return new SecretKeySpec(derivedKeyBytes, "AES");
	}


	static String flatten(final KeyPair keyPair) {
		final ECPublicKey eckey = (ECPublicKey) keyPair.getPublic();
		return Hex.toHexString(eckey.getQ().getEncoded(true));
	}

}