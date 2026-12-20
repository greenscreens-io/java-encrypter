/*
 * Copyright (C) 2015, 2027 Green Screens Ltd.
 */
package io.greenscreens.client;

import java.nio.ByteBuffer;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.SecureRandom;
import java.security.Security;
import java.util.Objects;

import org.bouncycastle.jce.provider.BouncyCastleProvider;

/**
 * Initialize BouncyCastle library
 */
public enum SecurityProvider {
	;

	private static final byte[] ALPHANUM = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789".getBytes();
	private static final String PROVIDER_NAME = BouncyCastleProvider.PROVIDER_NAME;
	
	private static Provider provider;
	private static SecureRandom random;
	
	static {
		initialize();
	}

	public static void initialize() {
		if (Objects.nonNull(provider)) return;
		try {
			random = SecureRandom.getInstanceStrong();
			provider = getProvider();
		} catch (NoSuchAlgorithmException e) {
			e.printStackTrace();
		}
	}
	
	/**
	 * Helper 
	 * @param size
	 * @return
	 */
	public static byte[] getRandomString(final int size)  {
		
		final ByteBuffer cb = ByteBuffer.allocate(size);
		
        for (int i = 0; i < size; i++) {
            int rndIndex = random.nextInt(ALPHANUM.length);
            cb.put(ALPHANUM[rndIndex]);
        }
        return cb.array();
	}
	
	public static byte[] getRandom(final int size) {
		final byte[] bytes = new byte[size];
		random.nextBytes(bytes);
		return bytes;
	}

	public static String provider() {
		return BouncyCastleProvider.PROVIDER_NAME;
	}
	
	private static Provider getProvider() {
		
		Provider provider = null;
		final Provider [] providers = Security.getProviders();
		if (providers.length > 0) {
			if (providers[0].getName().equals(PROVIDER_NAME)) {
				provider = providers[0];
				return provider;
			}
		}
		
		provider = new BouncyCastleProvider();
		Security.removeProvider(PROVIDER_NAME);
		Security.insertProviderAt(provider, 1);
		
		return provider;
	}
	
	public static Provider get() {
		return provider;
	}
	
}
