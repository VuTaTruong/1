package com.vutaride.app.protection

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object PinSecurity {
    private const val PREF="vuta_security"
    private fun derive(pin:String,salt:ByteArray):ByteArray {
        val spec=PBEKeySpec(pin.toCharArray(),salt,150_000,256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
    fun configured(c:Context)=c.getSharedPreferences(PREF,0).contains("pin_hash")
    fun createRecoveryCode(c:Context):String {
        val code=(1..10).joinToString(""){java.security.SecureRandom().nextInt(10).toString()}
        val salt=ByteArray(16).also{java.security.SecureRandom().nextBytes(it)}
        c.getSharedPreferences(PREF,0).edit().putString("recovery_salt",Base64.encodeToString(salt,Base64.NO_WRAP)).putString("recovery_hash",Base64.encodeToString(derive(code,salt),Base64.NO_WRAP)).apply()
        return code
    }
    fun verifyRecovery(c:Context,code:String):Boolean {
        val p=c.getSharedPreferences(PREF,0);val salt=p.getString("recovery_salt",null)?:return false;val hash=p.getString("recovery_hash",null)?:return false
        val ok=try{java.security.MessageDigest.isEqual(derive(code,Base64.decode(salt,Base64.NO_WRAP)),Base64.decode(hash,Base64.NO_WRAP))}catch(_:Exception){false}
        if(ok)p.edit().remove("recovery_salt").remove("recovery_hash").apply()
        return ok
    }
    fun set(c:Context,pin:String) {
        require(pin.length in 4..6 && pin.all(Char::isDigit))
        val salt=ByteArray(16).also{java.security.SecureRandom().nextBytes(it)}
        val p=c.getSharedPreferences(PREF,0)
        p.edit()
            .putString("pin_salt",Base64.encodeToString(salt,Base64.NO_WRAP))
            .putString("pin_hash",Base64.encodeToString(derive(pin,salt),Base64.NO_WRAP))
            .remove("failed_attempts")
            .remove("locked_until")
            .apply()
    }
    private const val MAX_PIN_ATTEMPTS = 5
    private const val PIN_LOCKOUT_MS = 5 * 60 * 1000L

    /** Remaining lockout time for PIN entry; zero means PIN entry is available. */
    fun pinLockoutRemainingMs(c:Context):Long {
        val until=c.getSharedPreferences(PREF,0).getLong("locked_until",0L)
        return (until-System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun pinFailureMessage(c:Context):String {
        val remaining=pinLockoutRemainingMs(c)
        if(remaining>0L) {
            val minutes=((remaining+59_999L)/60_000L).coerceAtLeast(1L)
            return "PIN đã bị khóa. Vui lòng thử lại sau $minutes phút hoặc dùng sinh trắc học."
        }
        val attempts=c.getSharedPreferences(PREF,0).getInt("failed_attempts",0)
        val left=(MAX_PIN_ATTEMPTS-attempts).coerceAtLeast(0)
        return "PIN không chính xác. Bạn còn $left lần thử."
    }

    fun verify(c:Context,pin:String):Boolean {
        val p=c.getSharedPreferences(PREF,0)
        val now=System.currentTimeMillis()
        if(now<p.getLong("locked_until",0L)) return false
        val salt=p.getString("pin_salt",null)?:return false
        val expected=p.getString("pin_hash",null)?:return false
        val ok=try {
            java.security.MessageDigest.isEqual(
                derive(pin,Base64.decode(salt,Base64.NO_WRAP)),
                Base64.decode(expected,Base64.NO_WRAP)
            )
        } catch(_:Exception){false}
        if(ok) {
            p.edit().remove("failed_attempts").remove("locked_until").apply()
        } else {
            val attempts=p.getInt("failed_attempts",0)+1
            val edit=p.edit()
            if(attempts>=MAX_PIN_ATTEMPTS) {
                edit.putLong("locked_until",now+PIN_LOCKOUT_MS)
                    .putInt("failed_attempts",0)
            } else {
                edit.putInt("failed_attempts",attempts)
            }
            edit.apply()
        }
        return ok
    }
}

object BackupCrypto {
    private fun derive(password:String,salt:ByteArray):SecretKey {
        val spec=PBEKeySpec(password.toCharArray(),salt,200_000,256)
        return SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,"AES")
    }
    fun encrypt(plain:ByteArray,password:String):ByteArray {
        require(password.length>=8) { "Mật khẩu sao lưu phải có ít nhất 8 ký tự" }
        val salt=ByteArray(16).also{java.security.SecureRandom().nextBytes(it)}
        val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,derive(password,salt))
        val iv=c.iv;val out=c.doFinal(plain)
        return "VUTABK02".toByteArray()+salt+byteArrayOf(iv.size.toByte())+iv+out
    }
    fun decrypt(data:ByteArray,password:String):ByteArray {
        require(data.size>38 && String(data.copyOfRange(0,8))=="VUTABK02") { "Sai định dạng bản sao lưu" }
        val salt=data.copyOfRange(8,24);val n=data[24].toInt() and 255
        require(n in 12..16 && data.size>25+n) { "Tệp sao lưu bị lỗi" }
        val iv=data.copyOfRange(25,25+n);val cipher=data.copyOfRange(25+n,data.size)
        val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,derive(password,salt),GCMParameterSpec(128,iv))
        return c.doFinal(cipher)
    }
}
