package com.example.relaydemo.core

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Demo AEAD seal (AES-256-GCM). Production SDK uses its own session cipher. */
class SealBox(key: ByteArray) {
    private val keySpec = SecretKeySpec(key, "AES")
    private val random = SecureRandom()

    fun seal(plain: ByteArray, ad: String): ByteArray {
        val nonce = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(128, nonce))
        cipher.updateAAD(ad.toByteArray(Charsets.UTF_8))
        return nonce + cipher.doFinal(plain)
    }

    fun open(sealed: ByteArray, ad: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(128, sealed.copyOfRange(0, 12)))
        cipher.updateAAD(ad.toByteArray(Charsets.UTF_8))
        return cipher.doFinal(sealed.copyOfRange(12, sealed.size))
    }

    companion object {
        fun demoKey(seed: Byte): ByteArray = ByteArray(32) { (seed + it).toByte() }
    }
}
