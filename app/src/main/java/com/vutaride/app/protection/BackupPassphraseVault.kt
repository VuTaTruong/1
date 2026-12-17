package com.vutaride.app.protection

import android.content.Context
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Stores the auto-backup passphrase encrypted by an Android Keystore key. */
object BackupPassphraseVault {
    private const val ALIAS = "VutaCallGuardAutoBackupKey"
    private const val PREF = "vuta_cloud_backup"
    private const val KEY = "encrypted_passphrase"
    private fun key(): SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(ALIAS,null) as? SecretKey)?.let{return it}
        val gen=KeyGenerator.getInstance("AES","AndroidKeyStore")
        gen.init(android.security.keystore.KeyGenParameterSpec.Builder(ALIAS,android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return gen.generateKey()
    }
    fun save(context:Context,password:String){require(password.length>=8);val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());val blob=c.iv+c.doFinal(password.toByteArray(Charsets.UTF_8));context.getSharedPreferences(PREF,0).edit().putString(KEY,Base64.encodeToString(blob,Base64.NO_WRAP)).apply()}
    fun read(context:Context):String?=try{val b=Base64.decode(context.getSharedPreferences(PREF,0).getString(KEY,null),Base64.NO_WRAP);val iv=b.copyOfRange(0,12);val data=b.copyOfRange(12,b.size);val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,iv));String(c.doFinal(data),Charsets.UTF_8)}catch(_:Exception){null}
    fun clear(context:Context){context.getSharedPreferences(PREF,0).edit().remove(KEY).remove("folder_uri").apply();try{KeyStore.getInstance("AndroidKeyStore").apply{load(null);deleteEntry(ALIAS)}}catch(_:Exception){}}
}
